import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const UA =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36";

const CHANNELS = [
  { id: "UCUn0hEbVJc273anl_0ozDMQ", name: "Ani-One Indonesia", handle: "@AniOneID" },
  { id: "UCxxnxya_32jcKj4yN1_kD7A", name: "Muse Indonesia", handle: "@MuseIndonesia" },
];

// Playlist yang dipastikan diambil walau tidak muncul di halaman awal channel.
const EXPLICIT_PLAYLISTS = [
  {
    playlistId: "PLdr9D6IqDUpc",
    sourceUrl: "https://www.youtube.com/show/VLPLdr9D6IqDUpc?sbp=QAE%253D",
    aliases: [
      "tsuihou-sareta-cheat-fuyo-majutsushi",
      "penyihir pemberi cheat",
      "cheat fuyo majutsushi",
    ],
  },
];

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const outFile = path.join(root, "src", "data", "official-youtube.json");

function decodeXml(value) {
  return value
    .replace(/&#(\d+);/g, (_, code) => String.fromCodePoint(Number(code)))
    .replace(/&#x([0-9a-f]+);/gi, (_, code) => String.fromCodePoint(Number.parseInt(code, 16)))
    .replace(/&quot;/g, '"')
    .replace(/&apos;/g, "'")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&amp;/g, "&");
}

function pick(regex, value) {
  const match = value.match(regex);
  return match ? decodeXml(match[1].trim()) : "";
}

function episodeNumber(title) {
  const match = title.match(/episode\s+(\d+)/i) || title.match(/\beps?\s*(\d+)\b/i);
  return match ? Number.parseInt(match[1], 10) : null;
}

async function fetchText(url, timeoutMs = 25_000) {
  const response = await fetch(url, {
    headers: {
      "user-agent": UA,
      accept: "text/html,application/xml;q=0.9,*/*;q=0.8",
      "accept-language": "id-ID,id;q=0.9,en;q=0.8",
    },
    signal: AbortSignal.timeout(timeoutMs),
  });
  if (!response.ok) throw new Error(`HTTP ${response.status}`);
  return response.text();
}

function parsePlaylistFeed(xml, playlistId, meta) {
  const feedTitle = pick(/<title>([^<]*)<\/title>/i, xml);
  const feedChannel = pick(/<author>[\s\S]*?<name>([^<]*)<\/name>[\s\S]*?<\/author>/i, xml);
  const feedChannelUrl = pick(/<author>[\s\S]*?<uri>([^<]*)<\/uri>[\s\S]*?<\/author>/i, xml);

  const episodes = [...xml.matchAll(/<entry>([\s\S]*?)<\/entry>/gi)]
    .map((entry) => {
      const block = entry[1];
      const videoId = pick(/<yt:videoId>([^<]+)<\/yt:videoId>/i, block);
      const title = pick(/<title>([^<]+)<\/title>/i, block);
      const published = pick(/<published>([^<]+)<\/published>/i, block);
      if (!videoId) return null;
      return {
        videoId,
        title,
        episode: episodeNumber(title),
        published,
        thumbnail: `https://i.ytimg.com/vi/${videoId}/hqdefault.jpg`,
        url: `https://www.youtube.com/watch?v=${videoId}`,
      };
    })
    .filter(Boolean)
    .sort((a, b) => {
      if (a.episode != null && b.episode != null) return a.episode - b.episode;
      return a.published.localeCompare(b.published);
    });

  if (episodes.length === 0) return null;

  return {
    playlistId,
    title: meta.title || feedTitle,
    channel: meta.channel || feedChannel,
    channelId: meta.channelId || null,
    channelUrl: meta.channelUrl || feedChannelUrl || null,
    sourceUrl: meta.sourceUrl || `https://www.youtube.com/playlist?list=${playlistId}`,
    playlistUrl: `https://www.youtube.com/playlist?list=${playlistId}`,
    cover: episodes[0]?.thumbnail ?? null,
    videoCount: meta.videoCount ?? episodes.length,
    aliases: meta.aliases ?? [],
    episodes,
  };
}

function collectPlaylistLockups(node, out) {
  if (!node || typeof node !== "object") return;
  if (node.lockupViewModel) {
    const lockup = node.lockupViewModel;
    const title = lockup?.metadata?.lockupMetadataViewModel?.title?.content;
    const serialized = JSON.stringify(lockup);
    const idMatch =
      serialized.match(/"url":"\/playlist\?list=(PL[^"]+)"/) ||
      serialized.match(/"playlistId":"(PL[^"]+)"/);
    const countMatch = serialized.match(/"text":"(\d+) video"/);
    const thumbMatch = serialized.match(/"url":"(https:\/\/i\.ytimg\.com\/[^"]+)"/);
    if (title && idMatch) {
      out.set(idMatch[1], {
        playlistId: idMatch[1],
        title,
        videoCount: countMatch ? Number.parseInt(countMatch[1], 10) : undefined,
        cover: thumbMatch ? thumbMatch[1].replace(/\\u0026/g, "&") : null,
      });
    }
  }
  for (const key of Object.keys(node)) collectPlaylistLockups(node[key], out);
}

async function fetchChannelPlaylists(channel) {
  const html = await fetchText(`https://www.youtube.com/channel/${channel.id}/playlists`);
  const match = html.match(/var ytInitialData = (\{.*?\});<\/script>/s);
  if (!match) throw new Error("ytInitialData tidak ditemukan");

  const data = JSON.parse(match[1]);
  const lockups = new Map();
  collectPlaylistLockups(data, lockups);

  return [...lockups.values()].map((item) => ({
    ...item,
    channel: channel.name,
    channelId: channel.id,
    channelUrl: `https://www.youtube.com/channel/${channel.id}`,
    aliases: [],
  }));
}

async function main() {
  const explicitIds = new Set(EXPLICIT_PLAYLISTS.map((item) => item.playlistId));
  const playlistMeta = new Map();

  for (const item of EXPLICIT_PLAYLISTS) {
    playlistMeta.set(item.playlistId, {
      ...item,
      title: "",
      channel: "",
      channelId: null,
      channelUrl: null,
    });
  }

  for (const channel of CHANNELS) {
    try {
      const playlists = await fetchChannelPlaylists(channel);
      console.log(`[youtube] ${channel.name}: ${playlists.length} playlist`);
      for (const playlist of playlists) {
        if (explicitIds.has(playlist.playlistId)) {
          const existing = playlistMeta.get(playlist.playlistId);
          playlistMeta.set(playlist.playlistId, { ...playlist, ...existing, title: existing.title || playlist.title, aliases: existing.aliases });
        } else {
          playlistMeta.set(playlist.playlistId, playlist);
        }
      }
    } catch (error) {
      console.warn(`[youtube] ${channel.name}: ${error.message}`);
    }
  }

  const entries = [...playlistMeta.values()];
  const results = [];
  const concurrency = 6;
  let cursor = 0;

  async function worker() {
    while (cursor < entries.length) {
      const meta = entries[cursor++];
      try {
        const xml = await fetchText(
          `https://www.youtube.com/feeds/videos.xml?playlist_id=${meta.playlistId}`,
        );
        const parsed = parsePlaylistFeed(xml, meta.playlistId, meta);
        if (parsed) results.push(parsed);
      } catch (error) {
        console.warn(`[youtube] feed ${meta.playlistId}: ${error.message}`);
      }
    }
  }

  await Promise.all(Array.from({ length: concurrency }, () => worker()));

  // Buang duplikat (channel + judul sama); pertahankan yang episodenya paling banyak.
  const uniqueMap = new Map();
  for (const playlist of results) {
    const key = `${playlist.channel}|${playlist.title.toLowerCase().replace(/[^a-z0-9]+/g, " ").trim()}`;
    const existing = uniqueMap.get(key);
    if (
      !existing ||
      playlist.episodes.length > existing.episodes.length ||
      (playlist.episodes.length === existing.episodes.length &&
        playlist.aliases.length > existing.aliases.length)
    ) {
      uniqueMap.set(key, playlist);
    }
  }
  const uniqueResults = [...uniqueMap.values()];

  uniqueResults.sort((a, b) => {
    const channelOrder = CHANNELS.findIndex((c) => c.name === a.channel) - CHANNELS.findIndex((c) => c.name === b.channel);
    if (channelOrder !== 0) return channelOrder;
    return a.title.localeCompare(b.title);
  });

  if (uniqueResults.length === 0) {
    console.warn("[youtube] tidak ada playlist yang berhasil diambil; file lama dipertahankan");
    return;
  }

  fs.mkdirSync(path.dirname(outFile), { recursive: true });
  fs.writeFileSync(
    outFile,
    JSON.stringify({ generatedAt: new Date().toISOString(), playlists: uniqueResults }, null, 2) + "\n",
    "utf8",
  );

  const episodeTotal = uniqueResults.reduce((total, playlist) => total + playlist.episodes.length, 0);
  console.log(`[youtube] ${uniqueResults.length} playlist, ${episodeTotal} episode -> ${outFile}`);
}

await main();