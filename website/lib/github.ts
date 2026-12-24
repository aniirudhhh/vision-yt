import "server-only";

import { GITHUB_OWNER, GITHUB_REPO } from "./site";
import {
  RELEASE_SNAPSHOT,
  type Release,
  type ReleaseAsset,
} from "./data/release-snapshot";

const API = "https://api.github.com";
const REVALIDATE = 3600;

export type RepoStats = {
  stars: number;
  forks: number;
  openIssues: number;
  license: string | null;
  source: "github" | "unavailable";
};

type GhRelease = {
  tag_name: string;
  name: string | null;
  published_at: string;
  html_url: string;
  body: string | null;
  prerelease: boolean;
  draft: boolean;
  assets: Array<{
    name: string;
    size: number;
    content_type?: string;
    browser_download_url: string;
    digest?: string | null;
  }>;
};

function ghHeaders(): Record<string, string> {
  const headers: Record<string, string> = {
    Accept: "application/vnd.github+json",
    "User-Agent": "vision-website",
  };
  // Server-side only. Never exposed to the client.
  const token = process.env.GITHUB_TOKEN;
  if (token) headers.Authorization = `Bearer ${token}`;
  return headers;
}

function isApk(name: string): boolean {
  return /\.apk$/i.test(name);
}

function toAsset(a: GhRelease["assets"][number]): ReleaseAsset {
  const digest = a.digest ?? undefined;
  const sha256 =
    digest && digest.startsWith("sha256:") ? digest.slice(7) : null;
  return {
    name: a.name,
    size: a.size,
    contentType: a.content_type ?? "application/octet-stream",
    downloadUrl: a.browser_download_url,
    sha256,
    recommended: false,
  };
}

function normalizeRelease(r: GhRelease): Release {
  const assets = (r.assets ?? []).filter((a) => isApk(a.name)).map(toAsset);
  const recommended =
    assets.find((a) => isApk(a.name) && !/unminified/i.test(a.name)) ??
    assets.find((a) => isApk(a.name)) ??
    assets[0];
  if (recommended) recommended.recommended = true;
  return {
    tag: r.tag_name,
    version: (r.tag_name ?? "").replace(/^v/i, ""),
    name: r.name ?? r.tag_name,
    publishedAt: r.published_at,
    htmlUrl: r.html_url,
    body: r.body ?? "",
    prerelease: Boolean(r.prerelease),
    assets,
    source: "github",
  };
}

/** Latest stable release, falling back to the bundled snapshot on failure. */
export async function getLatestRelease(): Promise<Release> {
  try {
    const res = await fetch(
      `${API}/repos/${GITHUB_OWNER}/${GITHUB_REPO}/releases/latest`,
      { headers: ghHeaders(), next: { revalidate: REVALIDATE } },
    );
    if (!res.ok) throw new Error(`GitHub responded ${res.status}`);
    const data = (await res.json()) as GhRelease;
    return normalizeRelease(data);
  } catch {
    return RELEASE_SNAPSHOT;
  }
}

/** Recent releases for changelog context (excluding drafts). */
export async function getRecentReleases(limit = 5): Promise<Release[]> {
  try {
    const res = await fetch(
      `${API}/repos/${GITHUB_OWNER}/${GITHUB_REPO}/releases?per_page=${limit}`,
      { headers: ghHeaders(), next: { revalidate: REVALIDATE } },
    );
    if (!res.ok) throw new Error(`GitHub responded ${res.status}`);
    const data = (await res.json()) as GhRelease[];
    return data.filter((r) => !r.draft).map(normalizeRelease);
  } catch {
    return [RELEASE_SNAPSHOT];
  }
}

export async function getRepoStats(): Promise<RepoStats> {
  try {
    const res = await fetch(`${API}/repos/${GITHUB_OWNER}/${GITHUB_REPO}`, {
      headers: ghHeaders(),
      next: { revalidate: REVALIDATE },
    });
    if (!res.ok) throw new Error(`GitHub responded ${res.status}`);
    const d = (await res.json()) as {
      stargazers_count: number;
      forks_count: number;
      open_issues_count: number;
      license: { spdx_id: string | null } | null;
    };
    return {
      stars: d.stargazers_count ?? 0,
      forks: d.forks_count ?? 0,
      openIssues: d.open_issues_count ?? 0,
      license: d.license?.spdx_id ?? null,
      source: "github",
    };
  } catch {
    return { stars: 0, forks: 0, openIssues: 0, license: null, source: "unavailable" };
  }
}

/** Human-readable byte size, e.g. 10156358 -> "9.7 MB". */
export function formatBytes(bytes: number): string {
  if (!bytes || bytes < 0) return "—";
  const units = ["B", "KB", "MB", "GB"];
  let value = bytes;
  let i = 0;
  while (value >= 1024 && i < units.length - 1) {
    value /= 1024;
    i += 1;
  }
  const digits = value >= 100 || i === 0 ? 0 : 1;
  return `${value.toFixed(digits)} ${units[i]}`;
}

export function formatReleaseDate(iso: string): string {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "—";
  return d.toLocaleDateString("en-US", {
    year: "numeric",
    month: "long",
    day: "numeric",
  });
}

/** Extracts a bullet list under a "### <section>" heading from release notes. */
export function extractHighlights(body: string, section = "Highlights"): string[] {
  if (!body) return [];
  const lines = body.split("\n");
  const start = lines.findIndex((l) =>
    new RegExp(`^#{1,6}\\s*${section}`, "i").test(l.trim()),
  );
  if (start === -1) return [];
  const out: string[] = [];
  for (let i = start + 1; i < lines.length; i += 1) {
    const line = lines[i].trim();
    if (/^#{1,6}\s/.test(line)) break;
    const m = line.match(/^[-*]\s+(.*)$/);
    if (m) out.push(m[1].replace(/\s+/g, " ").trim());
  }
  return out;
}
