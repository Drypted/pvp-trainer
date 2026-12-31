#!/usr/bin/env node
/**
 * Publishes every built PVP Trainer jar to Modrinth and CurseForge.
 *
 * Usage:
 *   node scripts/publish.mjs --modrinth <token> --curseforge <token>
 *
 * Tokens can also be provided through the MODRINTH_TOKEN and CURSEFORGE_TOKEN
 * environment variables.
 *
 * Options:
 *   --dry-run          Print what would be uploaded without sending requests.
 *   --force            Upload even if a Modrinth version already exists.
 *   --only <version>   Only publish the given Minecraft version (e.g. 26.4.1).
 *   --type <type>      Modrinth/CurseForge release type: release (default), beta, alpha.
 */

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, "..");

const MODRINTH_SLUG = "pvp-trainer";
const CURSEFORGE_PROJECT_ID = "1404595";

function parseArgs(argv) {
  const args = {
    modrinth: process.env.MODRINTH_TOKEN || "",
    curseforge: process.env.CURSEFORGE_TOKEN || "",
    dryRun: false,
    force: false,
    only: null,
    type: "release",
  };

  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    if (arg === "--modrinth") {
      const value = argv[i + 1];
      if (value && !value.startsWith("--")) {
        args.modrinth = value;
        i++;
      }
    } else if (arg === "--curseforge") {
      const value = argv[i + 1];
      if (value && !value.startsWith("--")) {
        args.curseforge = value;
        i++;
      }
    }
    else if (arg === "--dry-run") args.dryRun = true;
    else if (arg === "--force") args.force = true;
    else if (arg === "--only") args.only = argv[++i] || null;
    else if (arg === "--type") args.type = (argv[++i] || "release").toLowerCase();
    else if (arg === "--help" || arg === "-h") {
      console.log(fs.readFileSync(fileURLToPath(import.meta.url), "utf8").split("*/")[0]);
      process.exit(0);
    }
  }

  if (!["release", "beta", "alpha"].includes(args.type)) {
    throw new Error(`Invalid --type: ${args.type}`);
  }
  return args;
}

/**
 * Minimal parser for the subset of TOML used in stonecutter.properties.toml.
 */
function readProperties() {
  const text = fs.readFileSync(path.join(ROOT, "stonecutter.properties.toml"), "utf8");
  const root = {};
  let current = root;
  for (const rawLine of text.split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line || line.startsWith("#")) continue;

    const section = line.match(/^\["([^"]+)"\]$/);
    if (section) {
      current = root[section[1]] = root[section[1]] || {};
      continue;
    }

    const kv = line.match(/^([A-Za-z0-9_.-]+)\s*=\s*(.+)$/);
    if (!kv) continue;
    const [, key, rawValue] = kv;
    let value;
    if (rawValue.startsWith("[") && rawValue.endsWith("]")) {
      value = rawValue
        .slice(1, -1)
        .split(",")
        .map((v) => v.trim().replace(/^"|"$/g, ""))
        .filter(Boolean);
    } else if (rawValue.startsWith('"') && rawValue.endsWith('"')) {
      value = rawValue.slice(1, -1);
    } else {
      value = rawValue;
    }
    current[key] = value;
  }
  return root;
}

function getVersions(properties) {
  return Object.entries(properties)
    .filter(([key, value]) => /^\d/.test(key) && typeof value === "object" && !Array.isArray(value))
    .map(([version, data]) => ({ version, ...data }));
}

async function modrinthRequest(token, method, endpoint, body) {
  const headers = { "User-Agent": "pvp-trainer-publisher/1.0 (https://github.com/Drypted/pvp-trainer)" };
  // Modrinth personal access tokens use the raw token in the Authorization header (no "Bearer" prefix)
  if (token) headers.Authorization = token;
  const res = await fetch(`https://api.modrinth.com/v2${endpoint}`, { method, headers, body });
  const text = await res.text();
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    // keep raw text
  }
  if (!res.ok) {
    throw new Error(`Modrinth ${method} ${endpoint} -> ${res.status}: ${text.slice(0, 500)}`);
  }
  return json;
}

async function resolveModrinthIds(token) {
  const ids = {};
  // These are public endpoints; do not send the token so scope-restricted tokens still work.
  for (const [key, slug] of Object.entries({
    project: MODRINTH_SLUG,
    fabricApi: "fabric-api",
    clothConfig: "cloth-config",
    modMenu: "modmenu",
  })) {
    const project = await modrinthRequest(null, "GET", `/project/${slug}`);
    ids[key] = project.id;
  }
  return ids;
}

async function existingModrinthVersions(projectId) {
  const versions = await modrinthRequest(null, "GET", `/project/${projectId}/version`);
  return new Set(versions.map((v) => v.version_number));
}

function readChangelog(properties) {
  const changelogPath = path.join(ROOT, "CHANGELOG.md");
  return fs.existsSync(changelogPath) ? fs.readFileSync(changelogPath, "utf8").trim() : "";
}

async function publishModrinth(args, meta, ids, existing) {
  const { version, mcReleases } = meta;
  const jarPath = meta.jarPath;
  const versionNumber = `${args.modVersion}+${version}`;

  if (existing.has(versionNumber) && !args.force) {
    console.log(`  [Modrinth] skip ${versionNumber} (already published)`);
    return { skipped: true };
  }

  if (args.dryRun) {
    console.log(`  [Modrinth] would upload ${path.basename(jarPath)} as ${versionNumber} (${mcReleases.join(", ")})`);
    return { ok: true };
  }

  const changelog = [meta.changelog, `Variant built for Minecraft ${version}.`].filter(Boolean).join("\n\n");

  const data = {
    project_id: ids.project,
    name: `v${args.modVersion} for Minecraft ${version}`,
    version_number: versionNumber,
    changelog,
    game_versions: mcReleases,
    version_type: args.type,
    loaders: ["fabric"],
    featured: false,
    file_parts: ["file"],
    primary_file: "file",
    dependencies: [
      { project_id: ids.fabricApi, dependency_type: "required" },
      { project_id: ids.clothConfig, dependency_type: "required" },
      { project_id: ids.modMenu, dependency_type: "optional" },
    ],
  };

  const form = new FormData();
  form.append("data", JSON.stringify(data));
  form.append("file", new Blob([fs.readFileSync(jarPath)]), path.basename(jarPath));

  const created = await modrinthRequest(args.modrinth, "POST", "/version", form);
  console.log(`  [Modrinth] uploaded ${versionNumber} -> ${created.id}`);
  return { ok: true, id: created.id };
}

async function publishCurseForge(args, meta) {
  const { version, mcReleases } = meta;
  const jarPath = meta.jarPath;
  const displayName = `v${args.modVersion}-MC-${version}`;
  const changelog = [meta.changelog, `Variant built for Minecraft ${version}.`].filter(Boolean).join("\n\n");

  const metadata = {
    changelog,
    changelogType: "markdown",
    displayName,
    // CurseForge accepts game version names; the numeric ids differ per game.
    gameVersionNames: [...mcReleases, "Fabric", "Client"],
    releaseType: args.type,
  };

  if (args.dryRun) {
    console.log(`  [CurseForge] would upload ${path.basename(jarPath)} as ${displayName} (${metadata.gameVersionNames.join(", ")})`);
    return { ok: true };
  }

  const form = new FormData();
  form.append("metadata", JSON.stringify(metadata));
  form.append("file", new Blob([fs.readFileSync(jarPath)]), path.basename(jarPath));

  const res = await fetch(
    `https://minecraft.curseforge.com/api/projects/${CURSEFORGE_PROJECT_ID}/upload-file`,
    {
      method: "POST",
      headers: {
        "X-Api-Token": args.curseforge,
        "User-Agent": "pvp-trainer-publisher/1.0",
      },
      body: form,
    }
  );
  const text = await res.text();
  if (!res.ok) {
    throw new Error(`CurseForge upload ${displayName} -> ${res.status}: ${text.slice(0, 500)}`);
  }
  console.log(`  [CurseForge] uploaded ${displayName}: ${text.replace(/\s+/g, " ").slice(0, 200)}`);
  return { ok: true };
}

async function main() {
  const args = parseArgs(process.argv.slice(2));
  const properties = readProperties();

  args.modVersion = properties["mod.version"];
  const allVersions = getVersions(properties);
  const metaList = allVersions
    .filter((v) => !args.only || v.version === args.only)
    .map((v) => {
      const jarPath = path.join(
        ROOT,
        "build",
        "libs",
        v.version,
        `${properties["mod.id"]}-${args.modVersion}+${v.version}.jar`
      );
      const mcReleases = Array.isArray(v["mod.mc_releases"]) ? v["mod.mc_releases"] : [v.version];
      return {
        version: v.version,
        mcReleases,
        jarPath,
        changelog: readChangelog(properties),
      };
    })
    .filter((meta) => {
      if (!fs.existsSync(meta.jarPath)) {
        console.warn(`Skipping ${meta.version}: missing ${path.relative(ROOT, meta.jarPath)} (run the build first)`);
        return false;
      }
      return true;
    });

  if (metaList.length === 0) {
    throw new Error("No built jars found. Run `./gradlew buildAndCollect` first.");
  }

  const publishModrinthEnabled = Boolean(args.modrinth) || args.dryRun;
  const publishCurseForgeEnabled = Boolean(args.curseforge) || args.dryRun;

  if (!publishModrinthEnabled && !publishCurseForgeEnabled) {
    throw new Error("No API tokens provided. Pass --modrinth/--curseforge or set MODRINTH_TOKEN/CURSEFORGE_TOKEN.");
  }

  let ids = null;
  let existing = new Set();
  let modrinthError = null;
  if (!args.dryRun && args.modrinth) {
    try {
      ids = await resolveModrinthIds(args.modrinth);
      existing = await existingModrinthVersions(ids.project);
    } catch (error) {
      modrinthError = error.message;
      console.error(`Modrinth setup failed, skipping Modrinth: ${error.message}`);
    }
  }

  const results = [];
  for (const meta of metaList) {
    console.log(`Publishing Minecraft ${meta.version} (${path.relative(ROOT, meta.jarPath)})`);
    const entry = { version: meta.version };

    if (args.modrinth || args.dryRun) {
      try {
        if (args.dryRun) {
          entry.modrinth = await publishModrinth(args, meta, null, existing);
        } else if (args.modrinth && ids) {
          entry.modrinth = await publishModrinth(args, meta, ids, existing);
        } else if (modrinthError) {
          entry.modrinth = { error: modrinthError };
        }
      } catch (error) {
        console.error(`  [Modrinth] FAILED: ${error.message}`);
        entry.modrinth = { error: error.message };
      }
    }

    if (args.curseforge || args.dryRun) {
      try {
        entry.curseforge = await publishCurseForge(args, meta);
      } catch (error) {
        console.error(`  [CurseForge] FAILED: ${error.message}`);
        entry.curseforge = { error: error.message };
      }
    }

    results.push(entry);
    await new Promise((resolve) => setTimeout(resolve, args.dryRun ? 0 : 1000));
  }

  const failed = results.filter((r) => r.modrinth?.error || r.curseforge?.error);
  console.log(`\nDone: ${results.length - failed.length}/${results.length} variants published without errors.`);
  if (failed.length > 0) {
    for (const f of failed) {
      console.error(`- ${f.version}: ${f.modrinth?.error || f.curseforge?.error}`);
    }
    process.exitCode = 1;
  }
}

main().catch((error) => {
  console.error(error.stack || error.message || String(error));
  process.exit(1);
});
