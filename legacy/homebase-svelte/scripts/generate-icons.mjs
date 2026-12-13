// Génère public/icon/*.png : disque violet + « H » sombre. Usage : node scripts/generate-icons.mjs
import { writeFileSync } from 'node:fs';
import { deflateSync } from 'node:zlib';

const YELLOW = [165, 139, 255];
const INK = [27, 19, 56];

const crcTable = Array.from({ length: 256 }, (_, n) => {
  let c = n;
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
  return c >>> 0;
});
const crc32 = (buf) => {
  let c = 0xffffffff;
  for (const b of buf) c = crcTable[(c ^ b) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
};
const chunk = (type, data) => {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length);
  const body = Buffer.concat([Buffer.from(type), data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(body));
  return Buffer.concat([len, body, crc]);
};

function pixel(x, y, s) {
  const c = s / 2;
  const d = Math.hypot(x + 0.5 - c, y + 0.5 - c);
  const r = s / 2 - 0.5;
  const alpha = Math.max(0, Math.min(1, r - d + 0.5));
  if (alpha === 0) return [0, 0, 0, 0];
  const u = x / s;
  const v = y / s;
  const inH =
    v > 0.28 &&
    v < 0.72 &&
    ((u > 0.3 && u < 0.42) ||
      (u > 0.58 && u < 0.7) ||
      (u >= 0.42 && u <= 0.58 && v > 0.45 && v < 0.55));
  return [...(inH ? INK : YELLOW), Math.round(alpha * 255)];
}

for (const size of [16, 32, 48, 96, 128]) {
  const raw = Buffer.alloc((size * 4 + 1) * size);
  for (let y = 0; y < size; y++) {
    raw[y * (size * 4 + 1)] = 0;
    for (let x = 0; x < size; x++) {
      Buffer.from(pixel(x, y, size)).copy(raw, y * (size * 4 + 1) + 1 + x * 4);
    }
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(size, 0);
  ihdr.writeUInt32BE(size, 4);
  ihdr[8] = 8;
  ihdr[9] = 6;
  const png = Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    chunk('IHDR', ihdr),
    chunk('IDAT', deflateSync(raw)),
    chunk('IEND', Buffer.alloc(0)),
  ]);
  writeFileSync(`public/icon/${size}.png`, png);
}
console.log('icônes générées');
