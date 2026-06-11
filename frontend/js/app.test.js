const assert = require('assert');
const fs = require('fs');
const vm = require('vm');

const source = fs.readFileSync('frontend/js/app.js', 'utf8');
const sandbox = {
  API_CONFIG: { BASE_URL: 'http://localhost:8081' },
  document: {
    getElementById: () => null,
    querySelectorAll: () => [],
  },
  window: {},
  FileReader: function FileReader() {},
  console,
};

vm.createContext(sandbox);
vm.runInContext(source, sandbox);

assert.strictEqual(
  sandbox.buildQRCodeUrl('data/qrcodes\\qrcode_demo.png'),
  'http://localhost:8081/qrcodes/qrcode_demo.png'
);

assert.strictEqual(
  sandbox.buildQRCodeUrl('data/qrcodes/qrcode_demo.png'),
  'http://localhost:8081/qrcodes/qrcode_demo.png'
);
