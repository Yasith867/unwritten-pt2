import fs from 'node:fs';
import { open, readFile, writeFile } from 'node:fs/promises';

const [url, output, totalText, chunkText = '524288'] = process.argv.slice(2);
if (!url || !output || !totalText) {
  throw new Error('usage: node download_range.mjs <url> <output> <total-bytes> [chunk-bytes]');
}

const total = Number(totalText);
const chunkSize = Number(chunkText);
const progressPath = `${output}.progress.json`;
let completed = new Set();

if (fs.existsSync(progressPath)) {
  try {
    completed = new Set(JSON.parse(await readFile(progressPath, 'utf8')));
  } catch {
    completed = new Set();
  }
}

const file = await open(output, fs.existsSync(output) ? 'r+' : 'w+');
await file.truncate(total);

try {
  for (let start = 0; start < total; start += chunkSize) {
    const end = Math.min(total - 1, start + chunkSize - 1);
    if (completed.has(start)) continue;

    let lastError;
    for (let attempt = 1; attempt <= 15; attempt++) {
      try {
        const response = await fetch(url, {
          headers: { Range: `bytes=${start}-${end}` },
          redirect: 'follow',
        });
        if (response.status !== 206) {
          throw new Error(`expected HTTP 206, received ${response.status}`);
        }
        const bytes = new Uint8Array(await response.arrayBuffer());
        if (bytes.length !== end - start + 1) {
          throw new Error(`short range ${start}-${end}: ${bytes.length} bytes`);
        }
        await file.write(bytes, 0, bytes.length, start);
        completed.add(start);
        await writeFile(progressPath, JSON.stringify([...completed]));
        if (completed.size % 20 === 0 || end === total - 1) {
          process.stdout.write(`${end + 1}/${total}\n`);
        }
        lastError = undefined;
        break;
      } catch (error) {
        lastError = error;
        await new Promise(resolve => setTimeout(resolve, Math.min(3000, attempt * 200)));
      }
    }
    if (lastError) throw lastError;
  }
} finally {
  await file.close();
}

const stats = fs.statSync(output);
if (stats.size !== total) throw new Error(`size mismatch: ${stats.size} != ${total}`);
process.stdout.write(`complete: ${output} (${stats.size} bytes)\n`);
