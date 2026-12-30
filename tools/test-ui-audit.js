const fs = require('fs');
const path = require('path');

const resDir = path.join(__dirname, '..', 'app', 'src', 'main', 'res');
const enXml = fs.readFileSync(path.join(resDir, 'values', 'strings.xml'), 'utf8');
const esXml = fs.readFileSync(path.join(resDir, 'values-es', 'strings.xml'), 'utf8');

function extractKeys(xml) {
  const keys = new Set();
  const re = /<string\s+name="([^"]+)"/g;
  let m;
  while ((m = re.exec(xml)) !== null) keys.add(m[1]);
  return keys;
}

const enKeys = extractKeys(enXml);
const esKeys = extractKeys(esXml);

const missingInEs = [...enKeys].filter(k => !esKeys.has(k));
const extraInEs = [...esKeys].filter(k => !enKeys.has(k));

const layoutDir = path.join(resDir, 'layout');
const hardcoded = [];
for (const file of fs.readdirSync(layoutDir)) {
  if (!file.endsWith('.xml')) continue;
  const content = fs.readFileSync(path.join(layoutDir, file), 'utf8');
  const re = /android:(text|hint|contentDescription)="([^"]+)"/g;
  let m;
  while ((m = re.exec(content)) !== null) {
    if (!m[2].startsWith('@string/')) {
      hardcoded.push({ file, attr: m[1], value: m[2] });
    }
  }
}

console.log(JSON.stringify({
  enCount: enKeys.size,
  esCount: esKeys.size,
  missingInEs,
  extraInEs,
  hardcodedLayoutStrings: hardcoded
}, null, 2));

if (missingInEs.length > 0 || extraInEs.length > 0 || hardcoded.length > 0) {
  process.exit(1);
}
