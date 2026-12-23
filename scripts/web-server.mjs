import http from "node:http";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..", "out");
const port = Number(process.env.PORT || 3000);

const MIME = {
  ".html": "text/html; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".mjs": "application/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".txt": "text/plain; charset=utf-8",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".ico": "image/x-icon",
  ".woff2": "font/woff2",
  ".woff": "font/woff",
};

function isFile(filePath) {
  try {
    return fs.statSync(filePath).isFile();
  } catch {
    return false;
  }
}

function resolveAsset(rawPath) {
  const pathname = decodeURIComponent(rawPath || "/");
  const clean = pathname.replace(/^\/+/, "");

  if (!clean) return path.join(root, "index.html");

  const candidates = [];

  if (clean.endsWith("/")) candidates.push(`${clean}index.html`);

  // Next static export: prefetch RSC memakai nama datar
  // "<dir>/__next.<segmen>.__PAGE__.txt" sedangkan file aslinya bertingkat.
  const marker = clean.lastIndexOf("/__next.");
  if (marker >= 0 && clean.endsWith(".__PAGE__.txt")) {
    const dir = clean.slice(0, marker);
    const name = clean.slice(marker + 1, clean.length - ".__PAGE__.txt".length);
    const rest = name.slice("__next.".length);
    const [first, ...others] = rest.split(".");
    const folder = ["__next." + first, ...others].join("/");
    candidates.push(`${dir}/${folder}/__PAGE__.txt`);
  }

  candidates.push(clean);

  if (!clean.includes(".")) {
    candidates.push(`${clean}/index.html`, `${clean}.html`);
  }

  for (const candidate of candidates) {
    const filePath = path.resolve(root, candidate);
    if (!filePath.startsWith(root + path.sep)) continue;
    if (isFile(filePath)) return filePath;
  }

  return null;
}

http
  .createServer((req, res) => {
    const url = new URL(req.url || "/", `http://localhost:${port}`);
    const filePath = resolveAsset(url.pathname);

    if (!filePath) {
      res.writeHead(404, { "content-type": "text/plain; charset=utf-8" });
      res.end("Not found");
      return;
    }

    res.writeHead(200, {
      "content-type": MIME[path.extname(filePath).toLowerCase()] || "application/octet-stream",
      "cache-control": "no-cache",
    });
    fs.createReadStream(filePath).pipe(res);
  })
  .listen(port, "0.0.0.0", () => {
    console.log(`AniVerse web berjalan di http://localhost:${port}`);
  });
