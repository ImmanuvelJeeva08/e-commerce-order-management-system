// Mock of the Shopwave backend contract (order-service + payment flow), for demos without MySQL / Redis / Kafka / Razorpay.
//   npm run mock   then   npm start        (API on :8080, UI on :4200)
// "Paying" is simulated: an order flips to PAID after the success page has polled it a few times.
const http = require('http'), fs = require('fs'), path = require('path'), url = require('url'), zlib = require('zlib');
const PORT = process.env.PORT || 8080;
const APP_URL = process.env.APP_URL || 'http://localhost:4200';   // where Razorpay would send the browser back to
const DIST = process.env.STATIC_DIR || '';                         // optional: also serve a built Angular app (used for tests)

const b64 = o => Buffer.from(JSON.stringify(o)).toString('base64url');
const makeJwt = c => `${b64({ alg: 'HS256', typ: 'JWT' })}.${b64({ ...c, iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + 3600 })}.sig`;
const claimsOf = req => { try { return JSON.parse(Buffer.from((req.headers.authorization || '').slice(7).split('.')[1], 'base64url').toString()); } catch { return null; } };

const users = {
  'admin@shop.test': { pw: 'admin123', uuid: 'admin-1', name: 'Store Admin', mobile: '9000000000', role: 'ADMIN' },
  'cust@shop.test':  { pw: 'pass1234', uuid: 'cust-1',  name: 'Asha Raman', mobile: '9876543210', role: 'CUSTOMER' },
};
const addresses = { 'cust-1': [{ addressLine1: '12 Palm Street', addressLine2: 'Near Lake View', city: 'Tirunelveli', state: 'Tamil Nadu', country: 'India', postalCode: '627001' }] };

// ---- tiny PNG generator so demo products have real images
function png(w, h, c1, c2) {
  const raw = Buffer.alloc((w * 3 + 1) * h);
  for (let y = 0; y < h; y++) {
    raw[y * (w * 3 + 1)] = 0;
    for (let x = 0; x < w; x++) {
      const t = (x / w + y / h) / 2, o = y * (w * 3 + 1) + 1 + x * 3;
      for (let k = 0; k < 3; k++) raw[o + k] = Math.round(c1[k] + (c2[k] - c1[k]) * t);
    }
  }
  const chunk = (type, data) => { const len = Buffer.alloc(4); len.writeUInt32BE(data.length); const td = Buffer.concat([Buffer.from(type), data]); const crc = Buffer.alloc(4); crc.writeUInt32BE(zlib.crc32(td) >>> 0); return Buffer.concat([len, td, crc]); };
  const ihdr = Buffer.alloc(13); ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4); ihdr[8] = 8; ihdr[9] = 2;
  return Buffer.concat([Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]), chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]);
}
const images = {};   // fileName -> { data, type }
const palettes = [[[214, 162, 82], [120, 74, 38]], [[88, 150, 160], [30, 70, 100]], [[170, 120, 150], [80, 40, 80]], [[120, 160, 100], [40, 90, 60]], [[210, 120, 100], [120, 40, 50]], [[110, 110, 150], [40, 40, 90]]];

const names = ['Walnut Desk Lamp', 'Ceramic Pour-over Set', 'Linen Throw Blanket', 'Steel Water Bottle', 'Cast Iron Skillet', 'Bamboo Cutting Board', 'Wool Felt Slippers', 'Glass Storage Jars', 'Cotton Tote Bag'];
let products = Array.from({ length: 27 }, (_, i) => {
  const p = {
    uuid: `p${String(i + 1).padStart(3, '0')}-aaaa-bbbb-cccc-dddddddddddd`,
    name: names[i % 9] + (i >= 9 ? ` ${Math.floor(i / 9) + 1}` : ''),
    price: 299 + i * 137.5, stockAvailable: i === 3 ? 0 : (i === 5 ? 3 : 40 - i), deleted: false, imageFileName: null, imageContentType: null,
    dateCreated: new Date(Date.now() - i * 86400000).toISOString().slice(0, 23), dateModified: new Date(Date.now() - i * 3600000).toISOString().slice(0, 23),
  };
  if (i < 6) { p.imageFileName = `seed-${i}.png`; p.imageContentType = 'image/png'; images[p.imageFileName] = { data: png(400, 300, ...palettes[i]), type: 'image/png' }; }
  return p;
});
const view = p => ({ uuid: p.uuid, name: p.name, price: p.price, stockAvailable: p.stockAvailable, dateCreated: p.dateCreated, dateModified: p.dateModified,
  imageUrl: p.imageFileName ? `/api/product/${p.uuid}/image?v=${p.imageFileName}` : null });

const orders = [];
const mkOrder = (i, status, c) => { const pr = products[i % 5], q = 1 + i % 3; return {
  orderId: `ord${String(i).padStart(5, '0')}-1111-2222-3333-444444444444`, customerId: c.id, customerName: c.name, customerEmail: c.email, orderStatus: status, currency: 'INR',
  items: [{ productId: pr.uuid, productName: pr.name, quantity: q, price: pr.price, totalPrice: pr.price * q }], totalAmount: pr.price * q, dateCreated: new Date(Date.now() - i * 1800000).toISOString().slice(0, 23) }; };
const statuses = ['PAID', 'PENDING_PAYMENT', 'PAID', 'CANCELLED', 'PAYMENT_FAILED'];
for (let i = 1; i <= 23; i++) orders.push(mkOrder(i, statuses[i % 5], { id: 'cust-9', name: 'Ravi Kumar', email: 'ravi@example.com' }));
orders.push(mkOrder(90, 'PENDING_PAYMENT', { id: 'cust-1', name: 'Asha Raman', email: 'cust@shop.test' }));
const polls = {};

const wrap = (data, message = 'OK') => ({ message, data });
const send = (res, code, obj) => { res.writeHead(code, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(obj)); };
const fail = (res, code, message, p = '') => send(res, code, { status: code, message, path: p, timestamp: new Date().toISOString() });
// Spring's classic Page JSON
const page = (arr, q) => { const n = +q.page || 0, s = +q.size || 10; return { content: arr.slice(n * s, (n + 1) * s), pageable: { pageNumber: n, pageSize: s }, totalElements: arr.length, totalPages: Math.max(1, Math.ceil(arr.length / s)), number: n, size: s, first: n === 0, last: (n + 1) * s >= arr.length }; };
const mime = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.ico': 'image/x-icon' };

function parseMultipart(buf, ctype) {
  const m = /boundary=(?:"([^"]+)"|([^;]+))/.exec(ctype || ''); if (!m) return [];
  const b = Buffer.from('--' + (m[1] || m[2])), parts = []; let pos = buf.indexOf(b);
  while (pos !== -1) {
    const next = buf.indexOf(b, pos + b.length); if (next === -1) break;
    const part = buf.subarray(pos + b.length + 2, next - 2), sep = part.indexOf('\r\n\r\n');
    parts.push({ head: part.subarray(0, sep).toString(), data: part.subarray(sep + 4) }); pos = next;
  }
  return parts;
}
function detect(d) {
  if (d.length < 12) return null;
  if (d[0] === 0xff && d[1] === 0xd8 && d[2] === 0xff) return 'image/jpeg';
  if (d.subarray(0, 8).equals(Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]))) return 'image/png';
  if (d.subarray(0, 4).toString() === 'RIFF' && d.subarray(8, 12).toString() === 'WEBP') return 'image/webp';
  return null;
}

const handler = (req, res) => {
  const chunks = []; req.on('data', d => chunks.push(d)); req.on('end', () => {
    const raw = Buffer.concat(chunks), u = url.parse(req.url, true), p = u.pathname, q = u.query;
    const isApi = p.startsWith('/api') || p.startsWith('/admin') || p.startsWith('/auth');
    if (!isApi) {
      if (!DIST) return fail(res, 404, 'API-only mock. Open the Angular app at ' + APP_URL);
      let f = path.join(DIST, p === '/' ? 'index.html' : p);
      if (!fs.existsSync(f) || fs.statSync(f).isDirectory()) f = path.join(DIST, 'index.html');
      res.writeHead(200, { 'Content-Type': mime[path.extname(f)] || 'application/octet-stream' }); return res.end(fs.readFileSync(f));
    }
    const isJson = (req.headers['content-type'] || '').includes('json');
    let json = {}; if (raw.length && isJson) { try { json = JSON.parse(raw.toString()); } catch { return fail(res, 400, 'Malformed JSON', p); } }

    // ---- public
    if (p === '/auth/login' && req.method === 'POST') {
      const usr = users[json.email]; if (!usr || usr.pw !== json.password) return fail(res, 401, 'Bad credentials', p);
      return send(res, 200, { accessToken: makeJwt({ sub: json.email, roles: ['ROLE_' + usr.role] }), tokenType: 'Bearer' });   // no uid/name claims, like the real service
    }
    if (p === '/api/customer/create' && req.method === 'POST') {
      if (users[json.email]) return fail(res, 409, 'A record with the same unique value (for example e-mail or mobile number) already exists.', p);
      const uuid = 'cust-' + (Object.keys(users).length + 1);
      users[json.email] = { pw: json.password, uuid, name: json.name, mobile: json.mobileNumber, role: 'CUSTOMER' }; addresses[uuid] = json.addresses || [];
      return send(res, 201, wrap({ uuid, name: json.name, email: json.email, mobileNumber: json.mobileNumber }, 'Successfully Created'));
    }
    let m;
    if (req.method === 'GET' && p === '/api/product') {
      let list = products.filter(x => !x.deleted && (!q.q || x.name.toLowerCase().includes(q.q.toLowerCase())));
      const [f, d] = (q.sort || 'dateCreated,desc').split(',');
      if (['name', 'price', 'dateCreated', 'dateModified'].includes(f)) list = [...list].sort((a, b) => (a[f] > b[f] ? 1 : -1) * (d === 'asc' ? 1 : -1));
      const pg = page(list, { page: q.page, size: Math.min(+q.size || 12, 100) }); pg.content = pg.content.map(view); return send(res, 200, wrap(pg, 'Products retrieved successfully'));
    }
    if (req.method === 'GET' && (m = p.match(/^\/api\/product\/get\/(.+)$/))) { const x = products.find(y => y.uuid === m[1] && !y.deleted); return x ? send(res, 200, wrap(view(x))) : fail(res, 404, 'Product not found', p); }
    if (req.method === 'GET' && (m = p.match(/^\/api\/product\/([^/]+)\/image$/))) {
      const x = products.find(y => y.uuid === m[1] && !y.deleted); if (!x || !x.imageFileName) return fail(res, 404, 'This product has no image', p);
      const img = images[x.imageFileName]; res.writeHead(200, { 'Content-Type': img.type, 'Cache-Control': 'public, max-age=31536000, immutable', 'X-Content-Type-Options': 'nosniff' }); return res.end(img.data);
    }

    // ---- everything else needs a token
    const c = claimsOf(req); if (!c) return fail(res, 401, 'Unauthorized', p);
    const me = users[c.sub], isAdmin = c.roles.includes('ROLE_ADMIN'), isCust = c.roles.includes('ROLE_CUSTOMER');
    const need = ok => ok ? true : (fail(res, 403, 'Forbidden', p), false);

    if (p === '/api/customer/me') { if (!need(isCust)) return; return send(res, 200, wrap({ uuid: me.uuid, name: me.name, email: c.sub, mobileNumber: me.mobile, role: me.role })); }
    if ((m = p.match(/^\/api\/customer\/get\/(.+)$/))) {
      if (!need(isCust && me.uuid === m[1])) return;
      return send(res, 200, wrap({ userDetails: { uuid: me.uuid, name: me.name, email: c.sub, mobileNumber: me.mobile }, orderDetails: orders.filter(o => o.customerId === m[1]), addressDetails: addresses[m[1]] || [] }));
    }

    // ---- payment service (the real one is a separate app on :8082; this mock answers on that port too)
    if (req.method === 'GET' && (m = p.match(/^\/api\/payments\/orders\/([^/]+)$/))) {
      if (!need(isCust)) return;
      const id = decodeURIComponent(m[1]);
      const byDemo = { paid: 'PAID', pending: 'PAYMENT_PENDING', creating: 'CREATING', expired: 'EXPIRED', cancelled: 'CANCELLED', linkfail: 'LINK_CREATION_FAILED', reconcile: 'NEEDS_RECONCILIATION' };
      const notFound = () => send(res, 404, { timestamp: new Date().toISOString(), status: 404, code: 'PAYMENT_NOT_FOUND', message: 'Payment not found for order ' + id });
      let status, amountPaise = 149900;
      if (id.startsWith('demo-')) {
        // Demo ids let you show every screen: /payment-result?orderId=demo-paid | demo-pending | demo-slow | demo-expired | ...
        const kind = id.slice(5);
        if (kind === 'slow') { polls['pay:' + id] = (polls['pay:' + id] || 0) + 1; status = polls['pay:' + id] >= 3 ? 'PAID' : 'PAYMENT_PENDING'; }
        else if (kind === 'forbidden') return fail(res, 403, 'Forbidden', p);
        else if (byDemo[kind]) status = byDemo[kind];
        else return notFound();
      } else {
        const o = orders.find(x => x.orderId === id); if (!o) return notFound();
        if (o.customerId !== me.uuid) return fail(res, 403, 'Forbidden', p);
        amountPaise = Math.round(o.totalAmount * 100);
        status = { PAID: 'PAID', PENDING_PAYMENT: 'PAYMENT_PENDING', CREATED: 'CREATING', CANCELLED: 'CANCELLED', PAYMENT_FAILED: 'EXPIRED' }[o.orderStatus];
        if (o.orderId.startsWith('live') && o.orderStatus === 'PENDING_PAYMENT') {   // the "webhook" lands after a few polls
          polls['pay:' + id] = (polls['pay:' + id] || 0) + 1;
          if (polls['pay:' + id] >= 3) { o.orderStatus = 'PAID'; status = 'PAID'; }
        }
      }
      return send(res, 200, { paymentId: 'pay-' + id.slice(0, 8), orderId: id, providerPaymentId: status === 'PAID' ? 'pay_MOCK' + id.slice(-6) : null, status, amountPaise, currency: 'INR' });
    }

    // ---- admin: catalogue management
    if (p === '/api/product/create' && req.method === 'POST') {
      if (!need(isAdmin)) return; if (!json.name) return send(res, 400, { name: 'Product name is required' });
      const x = { uuid: 'n' + Date.now() + '-aaaa', name: json.name, price: json.price, stockAvailable: json.stockAvailable, deleted: false, imageFileName: null, imageContentType: null, dateCreated: new Date().toISOString().slice(0, 23), dateModified: new Date().toISOString().slice(0, 23) };
      products.unshift(x); return send(res, 201, wrap(view(x), 'Product created successfully'));
    }
    if (p === '/api/product/update' && req.method === 'PUT') {
      if (!need(isAdmin)) return; const i = products.findIndex(y => y.uuid === json.uuid && !y.deleted); if (i < 0) return fail(res, 404, 'Product not found', p);
      products[i] = { ...products[i], name: json.name, price: json.price, stockAvailable: json.stockAvailable, dateModified: new Date().toISOString().slice(0, 23) }; return send(res, 200, wrap(view(products[i])));
    }
    if (req.method === 'DELETE' && (m = p.match(/^\/api\/product\/delete\/(.+)$/))) { if (!need(isAdmin)) return; const x = products.find(y => y.uuid === m[1] && !y.deleted); if (!x) return fail(res, 404, 'Product not found', p); x.deleted = true; x.imageFileName = null; return send(res, 200, wrap(null, 'Product deleted successfully')); }
    if (req.method === 'POST' && (m = p.match(/^\/api\/product\/([^/]+)\/image$/))) {
      if (!need(isAdmin)) return; const x = products.find(y => y.uuid === m[1] && !y.deleted); if (!x) return fail(res, 404, 'Product not found', p);
      const part = parseMultipart(raw, req.headers['content-type']).find(pt => /name="file"/.test(pt.head));
      if (!part || !part.data.length) return fail(res, 400, 'Choose an image file to upload.', p);
      if (part.data.length > 5 * 1024 * 1024) return fail(res, 413, 'The image must be 5 MB or smaller.', p);
      const type = detect(part.data); if (!type) return fail(res, 400, 'Only JPEG, PNG or WebP images are allowed.', p);
      const name = `${Date.now()}-${Math.random().toString(16).slice(2)}.${type.split('/')[1]}`; images[name] = { data: part.data, type };
      x.imageFileName = name; x.imageContentType = type; x.dateModified = new Date().toISOString().slice(0, 23); return send(res, 200, wrap(view(x), 'Product image saved'));
    }
    if (req.method === 'DELETE' && (m = p.match(/^\/api\/product\/([^/]+)\/image$/))) { if (!need(isAdmin)) return; const x = products.find(y => y.uuid === m[1] && !y.deleted); if (!x) return fail(res, 404, 'Product not found', p); x.imageFileName = null; return send(res, 200, wrap(view(x), 'Product image removed')); }

    // ---- admin: orders + dashboard
    if (p === '/admin/orders') { if (!need(isAdmin)) return; return send(res, 200, wrap(page(orders.filter(o => !q.status || o.orderStatus === q.status), q))); }
    if (p === '/admin/dashboard') {
      if (!need(isAdmin)) return; const by = { CREATED: 0, PENDING_PAYMENT: 0, PAID: 0, PAYMENT_FAILED: 0, CANCELLED: 0 }; orders.forEach(o => by[o.orderStatus]++);
      const live = products.filter(x => !x.deleted);
      return send(res, 200, wrap({ totalOrders: orders.length, pendingOrders: by.PENDING_PAYMENT, totalProducts: live.length, paidRevenue: orders.filter(o => o.orderStatus === 'PAID').reduce((s, o) => s + o.totalAmount, 0), lowStockProducts: live.filter(x => x.stockAvailable <= 5).length, ordersByStatus: by }));
    }

    // ---- customer orders
    if (p.startsWith('/api/orders')) {
      if (!need(isCust)) return;
      if (p === '/api/orders/place' && req.method === 'POST') {
        if (!req.headers['idempotency-key']) return fail(res, 400, 'Idempotency-Key header is required', p);
        if (json.customerId !== me.uuid) return fail(res, 403, 'You cannot place an order for another customer', p);
        const items = [];
        for (const it of json.items) {
          const pr = products.find(y => y.uuid === it.productId && !y.deleted); if (!pr) return fail(res, 404, 'Product not found', p);
          if (pr.stockAvailable < it.quantity) return fail(res, 409, `Insufficient stock for ${pr.name}`, p);
          pr.stockAvailable -= it.quantity; items.push({ productId: pr.uuid, productName: pr.name, quantity: it.quantity, price: pr.price, totalPrice: pr.price * it.quantity });
        }
        const o = { orderId: `live${orders.length + 1}-1111-2222-3333-444444444444`, customerId: me.uuid, customerName: me.name, customerEmail: c.sub, orderStatus: 'PENDING_PAYMENT', currency: 'INR', items, totalAmount: items.reduce((s, i) => s + i.totalPrice, 0), dateCreated: new Date().toISOString().slice(0, 23) };
        orders.unshift(o);
        return send(res, 201, wrap({ order: o, payment: { paymentId: 'pay1', orderId: o.orderId, providerLinkId: 'plink', paymentUrl: `${APP_URL}/api/payments/razorpay/callback?orderId=${o.orderId}&razorpay_payment_id=pay_MOCK123&razorpay_payment_link_id=plink_MOCK123&razorpay_payment_link_reference_id=ref_MOCK&razorpay_payment_link_status=paid&razorpay_signature=mocksignature`, amountPaise: o.totalAmount * 100, currency: 'INR', status: 'CREATED' } }, 'Order placed'));
      }
      if (p === '/api/orders/my') return send(res, 200, wrap(orders.filter(o => o.customerId === me.uuid)));
      const o = (m = p.match(/^\/api\/orders\/(?:get|cancel|pay)\/(.+)$/)) && orders.find(x => x.orderId === m[1]);
      if (!o) return fail(res, 404, 'Order not found', p);
      if (o.customerId !== me.uuid) return fail(res, 403, 'Forbidden', p);
      if (p.startsWith('/api/orders/get/')) { polls[o.orderId] = (polls[o.orderId] || 0) + 1; if (o.orderStatus === 'PENDING_PAYMENT' && o.orderId.startsWith('live') && polls[o.orderId] >= 3) o.orderStatus = 'PAID'; return send(res, 200, wrap(o)); }
      if (p.startsWith('/api/orders/cancel/')) { if (!['PENDING_PAYMENT', 'CREATED'].includes(o.orderStatus)) return fail(res, 409, 'Only orders that are waiting for payment can be cancelled', p); o.orderStatus = 'CANCELLED'; return send(res, 200, wrap(o)); }
      if (p.startsWith('/api/orders/pay/')) { if (o.orderStatus !== 'PENDING_PAYMENT') return fail(res, 409, 'Only orders that are waiting for payment can be paid', p); return send(res, 200, wrap({ paymentUrl: `${APP_URL}/api/payments/razorpay/callback?orderId=${o.orderId}&razorpay_payment_id=pay_MOCK123&razorpay_payment_link_id=plink_MOCK123&razorpay_payment_link_reference_id=ref_MOCK&razorpay_payment_link_status=paid&razorpay_signature=mocksignature`, orderId: o.orderId, status: 'CREATED' }, 'Payment link ready')); }
    }
    fail(res, 404, 'No mock for ' + req.method + ' ' + p, p);
  });
};

const PAYMENT_PORT = process.env.PAYMENT_PORT || 8082;
http.createServer(handler).listen(PORT, () => {
  console.log(`Mock Shopwave API on http://localhost:${PORT}  (order service)`);
  console.log('  customer: cust@shop.test / pass1234\n  admin:    admin@shop.test / admin123');
  if (PAYMENT_PORT && String(PAYMENT_PORT) !== String(PORT)) {
    const pay = http.createServer(handler);
    pay.on('error', e => console.log(`  (payment service mock not started on :${PAYMENT_PORT}: ${e.code}. Fine if the real payment service is running)`));
    pay.listen(PAYMENT_PORT, () => console.log(`  also answering as the payment service on http://localhost:${PAYMENT_PORT}`));
  }
});
