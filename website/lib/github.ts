import { site } from "@/lib/site";
import { RELEASE_SNAPSHOT } from "@/lib/data/release-snapshot";

export interface ReleaseAsset {
  name: string;
  sizeBytes: number;
  downloadUrl: string;
  sha256: string | null;
  /** The unminified/no-R8 build intended for testing & comparison. */
  isUnminified: boolean;
}

export interface Release {
  tag: string;
  name: string;
  /** ISO-8601 publish timestamp. */
  publishedAt: string;
  htmlUrl: string;
  prerelease: boolean;
  /** Full release body (Markdown). */
  body: string;
  assets: ReleaseAsset[];
  source: "github" | "snapshot";
}

export interface RepoStats {
  stars: number;
  forks: number;
  openIssues: number;
}

const REVALIDATE_SECONDS = 60 * 60; // 1 hour

/**
 * GitHub requests are made server-side only. An optional GITHUB_TOKEN may be
 * supplied via the environment to raise the rate limit for high-traffic
 * deployments. The token is never bundled into client JavaScript.
 */
function githubHeaders(): HeadersInit {
  const headers: Record<string, string> = {
    Accept: "application/vnd.github+json",
    "X-GitHub-Api-Version": "2022-11-28",
    "User-Agent": "vision-website",
  };
  const token = process.env.GITHUB_TOKEN;
  if (token) headers.Authorization = `Bearer ${token}`;
  return headers;
}

interface RawAsset {
  name?: string;
  size?: number;
  browser_download_url?: string;
  digest?: string | null;
}

interface RawRelease {
  tag_name?: string;
  name?: string;
  published_at?: string;
  html_url?: string;
  prerelease?: boolean;
  draft?: boolean;
  body?: string;
  assets?: RawAsset[];
}

/** Normalise a GitHub release payload into the shape the UI consumes. */
function parseRelease(raw: RawRelease): Release | null {
  if (!raw.tag_name || raw.draft) return null;

  const assets: ReleaseAsset[] = (raw.assets ?? [])
    .filter((a): a is Required<Pick<RawAsset, "name" | "browser_download_url">> & RawAsset =>
      Boolean(a.name && a.browser_download_url && a.name.toLowerCase().endsWith(".apk")),
    )
    .map((a) => ({
      name: a.name,
      sizeBytes: a.size ?? 0,
      downloadUrl: a.browser_download_url,
      sha256: a.digest?.startsWith("sha256:")
        ? a.digest.slice("sha256:".length)
        : null,
      isUnminified: a.name.includes("unminified"),
    }));

  return {
    tag: raw.tag_name,
    name: raw.name ?? raw.tag_name,
    publishedAt: raw.published_at ?? new Date().toISOString(),
    htmlUrl: raw.html_url ?? site.github.releases,
    prerelease: Boolean(raw.prerelease),
    body: raw.body ?? "",
    assets,
    source: "github",
  };
}

/** Latest non-prerelease, non-draft release, falling back to a verified snapshot. */
export async function getLatestRelease(): Promise<Release> {
  try {
    const res = await fetch(site.github.releasesApi, {
      headers: githubHeaders(),
      next: { revalidate: REVALIDATE_SECONDS },
    });
    if (!res.ok) throw new Error(`GitHub responded ${res.status}`);

    const list = (await res.json()) as RawRelease[];
    const stable = list
      .map(parseRelease)
      .filter((r): r is Release => r !== null && !r.prerelease);

    // The /releases endpoint returns newest first, but sort defensively.
    stable.sort(
      (a, b) => Date.parse(b.publishedAt) - Date.parse(a.publishedAt),
    );
    return stable[0] ?? RELEASE_SNAPSHOT;
  } catch {
    return RELEASE_SNAPSHOT;
  }
}

/** A short list of recent releases (includes prereleases) for the changelog rail. */
export async function getRecentReleases(limit = 4): Promise<Release[]> {
  try {
    const res = await fetch(`${site.github.releasesApi}?per_page=${limit}`, {
      headers: githubHeaders(),
      next: { revalidate: REVALIDATE_SECONDS },
    });
    if (!res.ok) throw new Error(`GitHub responded ${res.status}`);

    const list = (await res.json()) as RawRelease[];
    const releases = list
      .map(parseRelease)
      .filter((r): r is Release => r !== null);
    return releases.length > 0 ? releases : [RELEASE_SNAPSHOT];
  } catch {
    return [RELEASE_SNAPSHOT];
  }
}

/** Repository statistics (stars, forks, open issues). */
export async function getRepoStats(): Promise<RepoStats | null> {
  try {
    const res = await fetch(site.github.starsApi, {
      headers: githubHeaders(),
      next: { revalidate: REVALIDATE_SECONDS },
    });
    if (!res.ok) throw new Error(`GitHub responded ${res.status}`);

    const data = (await res.json()) as {
      stargazers_count?: number;
      forks_count?: number;
      open_issues_count?: number;
    };
    if (typeof data.stargazers_count !== "number") return null;
    return {
      stars: data.stargazers_count,
      forks: data.forks_count ?? 0,
      openIssues: data.open_issues_count ?? 0,
    };
  } catch {
    return null;
  }
}

/** Turn a release body into a clean list of highlight bullets. */
export function extractHighlights(body: string): string[] {
  return body
    .split("\n")
    .map((line) => line.trim())
    .filter((line) => line.startsWith("- "))
    .map((line) => line.slice(2).trim())
    .filter(Boolean);
}

/** Human-friendly byte formatting (base 1000, matching release notes). */
export function formatBytes(bytes: number): string {
  if (!bytes || bytes < 0) return "—";
  const units = ["B", "KB", "MB", "GB"];
  const i = Math.min(
    units.length - 1,
    Math.floor(Math.log(bytes) / Math.log(1000)),
  );
  const value = bytes / Math.pow(1000, i);
  return `${value >= 10 || i === 0 ? Math.round(value) : value.toFixed(1)} ${units[i]}`;
}

/** Format an ISO timestamp as e.g. "December 23, 2026". */
export function formatReleaseDate(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "—";
  return date.toLocaleDateString("en-US", {
    year: "numeric",
    month: "long",
    day: "numeric",
    timeZone: "UTC",
  });
}

/** Short display version, e.g. "v0.2.9" -> "0.2.9". */
export function shortVersion(tag: string): string {
  return tag.replace(/^v/i, "");
}
