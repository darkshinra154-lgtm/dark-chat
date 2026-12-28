'use strict';

const express = require('express');
const { newId, sanitizeText } = require('../lib/security');
const { requireAuth } = require('../lib/passport');

function createBusinessRouter({ store }) {
  const router = express.Router();
  const auth = requireAuth(store);

  function defaultProfile(user) {
    return {
      userId: user.id,
      businessName: user.displayName || '',
      category: 'خدمات عامة',
      description: '',
      address: '',
      website: '',
      businessHours: 'السبت - الخميس، 9:00 ص - 6:00 م',
      greetingEnabled: false,
      greetingMessage: 'أهلاً بك! يسعدنا تواصلك معنا، سنرد عليك قريباً.',
      awayEnabled: false,
      awayMessage: 'نحن غير متاحين حالياً، سنعاود التواصل معك في أقرب وقت.',
      updatedAt: Date.now()
    };
  }

  // ===== BUSINESS PROFILE =====
  router.get('/business/profile', auth, (req, res) => {
    const profiles = store.get('business_profiles');
    const existing = profiles.find((p) => p.userId === req.user.id);
    res.json({ profile: existing || defaultProfile(req.user) });
  });

  router.get('/business/profile/:userId', auth, (req, res) => {
    const profiles = store.get('business_profiles');
    const existing = profiles.find((p) => p.userId === req.params.userId);
    if (!existing) return res.json({ profile: null });
    res.json({ profile: existing });
  });

  router.put('/business/profile', auth, (req, res) => {
    const profiles = store.get('business_profiles');
    let profile = profiles.find((p) => p.userId === req.user.id);
    if (!profile) {
      profile = defaultProfile(req.user);
      profiles.push(profile);
    }
    if (req.body?.businessName !== undefined) profile.businessName = sanitizeText(req.body.businessName, 100);
    if (req.body?.category !== undefined) profile.category = sanitizeText(req.body.category, 60);
    if (req.body?.description !== undefined) profile.description = sanitizeText(req.body.description, 400);
    if (req.body?.address !== undefined) profile.address = sanitizeText(req.body.address, 200);
    if (req.body?.website !== undefined) profile.website = sanitizeText(req.body.website, 200);
    if (req.body?.businessHours !== undefined) profile.businessHours = sanitizeText(req.body.businessHours, 160);
    if (req.body?.greetingEnabled !== undefined) profile.greetingEnabled = Boolean(req.body.greetingEnabled);
    if (req.body?.greetingMessage !== undefined) profile.greetingMessage = sanitizeText(req.body.greetingMessage, 400);
    if (req.body?.awayEnabled !== undefined) profile.awayEnabled = Boolean(req.body.awayEnabled);
    if (req.body?.awayMessage !== undefined) profile.awayMessage = sanitizeText(req.body.awayMessage, 400);
    profile.updatedAt = Date.now();
    store.save('business_profiles', profiles);
    res.json({ profile });
  });

  // ===== QUICK REPLIES =====
  router.get('/business/quick-replies', auth, (req, res) => {
    const replies = store.get('quick_replies')
      .filter((r) => r.userId === req.user.id)
      .sort((a, b) => b.createdAt - a.createdAt);
    res.json({ quickReplies: replies });
  });

  router.post('/business/quick-replies', auth, (req, res) => {
    const rawShortcut = sanitizeText(req.body?.shortcut, 32).replace(/^\/+/, '').replace(/\s+/g, '');
    const message = sanitizeText(req.body?.message, 1000);
    if (!rawShortcut || !message) {
      return res.status(400).json({ error: 'INVALID_QUICK_REPLY', message: 'أدخل الاختصار ونص الرد السريع.' });
    }
    const list = store.get('quick_replies');
    const duplicate = list.find((r) => r.userId === req.user.id && r.shortcut.toLowerCase() === rawShortcut.toLowerCase());
    if (duplicate) {
      return res.status(409).json({ error: 'DUPLICATE_SHORTCUT', message: 'هذا الاختصار مستخدم بالفعل.' });
    }
    const item = {
      id: newId('qr'),
      userId: req.user.id,
      shortcut: rawShortcut,
      message,
      createdAt: Date.now()
    };
    list.unshift(item);
    store.save('quick_replies', list);
    res.status(201).json({ quickReply: item });
  });

  router.patch('/business/quick-replies/:id', auth, (req, res) => {
    const list = store.get('quick_replies');
    const item = list.find((r) => r.id === req.params.id && r.userId === req.user.id);
    if (!item) return res.status(404).json({ error: 'NOT_FOUND', message: 'الرد السريع غير موجود.' });
    if (req.body?.shortcut !== undefined) {
      item.shortcut = sanitizeText(req.body.shortcut, 32).replace(/^\/+/, '').replace(/\s+/g, '');
    }
    if (req.body?.message !== undefined) {
      item.message = sanitizeText(req.body.message, 1000);
    }
    store.save('quick_replies', list);
    res.json({ quickReply: item });
  });

  router.delete('/business/quick-replies/:id', auth, (req, res) => {
    const next = store.get('quick_replies').filter((r) => !(r.id === req.params.id && r.userId === req.user.id));
    store.save('quick_replies', next);
    res.json({ ok: true });
  });

  // ===== SIMPLE CATALOG =====
  router.get('/business/catalog', auth, (req, res) => {
    const items = store.get('catalog_items')
      .filter((c) => c.userId === req.user.id)
      .sort((a, b) => b.createdAt - a.createdAt);
    res.json({ items });
  });

  router.get('/business/catalog/:userId', auth, (req, res) => {
    const items = store.get('catalog_items')
      .filter((c) => c.userId === req.params.userId && c.inStock !== false)
      .sort((a, b) => b.createdAt - a.createdAt);
    res.json({ items });
  });

  router.post('/business/catalog', auth, (req, res) => {
    const title = sanitizeText(req.body?.title, 100);
    if (!title) {
      return res.status(400).json({ error: 'INVALID_TITLE', message: 'أدخل اسم المنتج أو الخدمة.' });
    }
    const price = Number(req.body?.price || 0);
    const item = {
      id: newId('cat'),
      userId: req.user.id,
      title,
      price: Number.isFinite(price) && price >= 0 ? price : 0,
      currency: sanitizeText(req.body?.currency || 'ر.س', 12),
      description: sanitizeText(req.body?.description, 400),
      category: sanitizeText(req.body?.category || 'عام', 40),
      imageUrl: sanitizeText(req.body?.imageUrl, 512),
      inStock: req.body?.inStock !== false,
      createdAt: Date.now()
    };
    const list = store.get('catalog_items');
    list.unshift(item);
    store.save('catalog_items', list);
    res.status(201).json({ item });
  });

  router.patch('/business/catalog/:id', auth, (req, res) => {
    const list = store.get('catalog_items');
    const item = list.find((c) => c.id === req.params.id && c.userId === req.user.id);
    if (!item) return res.status(404).json({ error: 'NOT_FOUND', message: 'العنصر غير موجود.' });
    if (req.body?.title !== undefined) item.title = sanitizeText(req.body.title, 100);
    if (req.body?.price !== undefined) {
      const p = Number(req.body.price);
      if (Number.isFinite(p) && p >= 0) item.price = p;
    }
    if (req.body?.currency !== undefined) item.currency = sanitizeText(req.body.currency, 12);
    if (req.body?.description !== undefined) item.description = sanitizeText(req.body.description, 400);
    if (req.body?.category !== undefined) item.category = sanitizeText(req.body.category, 40);
    if (req.body?.inStock !== undefined) item.inStock = Boolean(req.body.inStock);
    store.save('catalog_items', list);
    res.json({ item });
  });

  router.delete('/business/catalog/:id', auth, (req, res) => {
    const next = store.get('catalog_items').filter((c) => !(c.id === req.params.id && c.userId === req.user.id));
    store.save('catalog_items', next);
    res.json({ ok: true });
  });

  return router;
}

module.exports = { createBusinessRouter };
