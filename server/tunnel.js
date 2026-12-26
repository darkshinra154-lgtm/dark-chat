'use strict';

require('dotenv').config();
const ngrok = require('@ngrok/ngrok');

async function startTunnel() {
  const port = Number(process.env.PORT || 3000);
  const authtoken = process.env.NGROK_AUTHTOKEN;
  const domain = process.env.NGROK_DOMAIN || undefined;
  if (!authtoken) {
    console.error('يرجى ضبط NGROK_AUTHTOKEN داخل ملف server/.env قبل تشغيل النفق.');
    process.exit(1);
  }
  const listener = await ngrok.forward({
    addr: port,
    authtoken,
    ...(domain ? { domain } : {})
  });
  console.log(`نفق ديجيتال شات يعمل على: ${listener.url()}`);
}

startTunnel().catch((err) => {
  console.error('تعذر تشغيل النفق:', err.message);
  process.exit(1);
});
