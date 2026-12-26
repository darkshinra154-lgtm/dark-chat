'use strict';

const fs = require('fs');
const path = require('path');

/**
 * Generates real vector-image sticker packs on disk (SVG files served over /stickers/...)
 * so stickers render as crisp transparent WhatsApp-style graphics instead of bare emojis.
 */
const DEFAULT_PACKS = [
  {
    id: 'pack_emerald_greetings',
    title: 'تحيات ديجيتال شات',
    author: 'ديجيتال شات',
    accent: '#10B981',
    stickers: [
      { id: 'st_salam', label: 'السلام عليكم', bg: '#065F46', fg: '#ECFDF5', badge: '#34D399', glyph: 'أهلًا', sub: 'سلامٌ ومحبة' },
      { id: 'st_morning', label: 'صباح الخير', bg: '#047857', fg: '#FEF3C7', badge: '#FBBF24', glyph: 'صباح', sub: 'يومك جميل' },
      { id: 'st_thanks', label: 'شكرًا جزيلًا', bg: '#064E3B', fg: '#FFFFFF', badge: '#6EE7B7', glyph: 'شكرًا', sub: 'يسعدني وجودك' },
      { id: 'st_ok', label: 'تمام يا بطل', bg: '#0F766E', fg: '#CCFBF1', badge: '#2DD4BF', glyph: 'تمام ✓', sub: 'على بركة الله' },
      { id: 'st_wow', label: 'روعة!', bg: '#059669', fg: '#FFFFFF', badge: '#A7F3D0', glyph: 'روعة', sub: 'إبداع حقيقي' },
      { id: 'st_soon', label: 'قريبًا جدًا', bg: '#115E59', fg: '#F0FDFA', badge: '#5EEAD4', glyph: 'جاي..', sub: 'ثواني وأوصلك' }
    ]
  },
  {
    id: 'pack_daily_moods',
    title: 'مشاعر اليوم',
    author: 'ديجيتال شات',
    accent: '#34D399',
    stickers: [
      { id: 'st_happy', label: 'سعيد', bg: '#065F46', fg: '#D1FAE5', badge: '#34D399', glyph: '^_^', sub: 'طاقة عالية' },
      { id: 'st_love', label: 'كل الحب', bg: '#064E3B', fg: '#FFE4E6', badge: '#FB7185', glyph: '♥', sub: 'تقدير كبير' },
      { id: 'st_coffee', label: 'وقت القهوة', bg: '#134E4A', fg: '#FEF3C7', badge: '#F59E0B', glyph: 'قهوة', sub: 'استراحة راقية' },
      { id: 'st_think', label: 'أفكّر', bg: '#0F766E', fg: '#E0F2FE', badge: '#38BDF8', glyph: 'هممم', sub: 'خليني أراجعها' },
      { id: 'st_celebrate', label: 'مبروك!', bg: '#047857', fg: '#FEF08A', badge: '#FACC15', glyph: 'مبروك', sub: 'ألف مبروك' },
      { id: 'st_night', label: 'تصبح على خير', bg: '#0A2620', fg: '#A7F3D0', badge: '#34D399', glyph: 'ليلة', sub: 'أحلام سعيدة' }
    ]
  }
];

function escapeXml(str) {
  return String(str || '').replace(/[<>&"']/g, (ch) => (
    { '<': '&lt;', '>': '&gt;', '&': '&amp;', '"': '&quot;', "'": '&apos;' }[ch]
  ));
}

function buildStickerSvg(item) {
  const glyph = escapeXml(item.glyph);
  const sub = escapeXml(item.sub);
  return `<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
  <defs>
    <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="${item.bg}"/>
      <stop offset="100%" stop-color="#090F0E"/>
    </linearGradient>
    <filter id="s" x="-20%" y="-20%" width="140%" height="140%">
      <feDropShadow dx="0" dy="14" stdDeviation="16" flood-color="#000000" flood-opacity="0.35"/>
    </filter>
  </defs>
  <rect x="44" y="56" width="424" height="390" rx="112" fill="url(#g)" stroke="${item.badge}" stroke-width="14" filter="url(#s)"/>
  <circle cx="408" cy="112" r="24" fill="${item.badge}" opacity="0.92"/>
  <circle cx="106" cy="390" r="14" fill="${item.badge}" opacity="0.45"/>
  <path d="M132 428 L88 470 L182 440 Z" fill="${item.bg}" stroke="${item.badge}" stroke-width="10" stroke-linejoin="round"/>
  <text x="256" y="255" text-anchor="middle" font-family="sans-serif" font-weight="800" font-size="92" fill="${item.fg}">${glyph}</text>
  <text x="256" y="338" text-anchor="middle" font-family="sans-serif" font-weight="600" font-size="40" fill="${item.badge}">${sub}</text>
</svg>`;
}

function seedStickerPacks(store) {
  const existing = store.get('stickers');
  const nextPacks = Array.isArray(existing) ? [...existing] : [];
  let changed = false;

  for (const pack of DEFAULT_PACKS) {
    const packDir = path.join(store.stickersDir, pack.id);
    fs.mkdirSync(packDir, { recursive: true });
    const items = [];
    for (const s of pack.stickers) {
      const filename = `${s.id}.svg`;
      const fullPath = path.join(packDir, filename);
      if (!fs.existsSync(fullPath)) {
        fs.writeFileSync(fullPath, buildStickerSvg(s), 'utf8');
      }
      items.push({
        id: s.id,
        label: s.label,
        imageUrl: `/stickers/${pack.id}/${filename}`,
        mimeType: 'image/svg+xml'
      });
    }
    if (!nextPacks.some((p) => p.id === pack.id)) {
      nextPacks.push({
        id: pack.id,
        title: pack.title,
        author: pack.author,
        accent: pack.accent,
        coverUrl: items[0].imageUrl,
        stickers: items,
        createdAt: Date.now()
      });
      changed = true;
    }
  }
  if (changed) {
    store.save('stickers', nextPacks);
  }
  return nextPacks;
}

module.exports = { seedStickerPacks, buildStickerSvg };
