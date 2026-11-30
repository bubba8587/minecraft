<!-- dte:A2,A1 -->

# Licenses and Modrinth content rules

Part of [Publishing and shipping](README.md): scope, sources and the other parts are there.

## Licenses

- `license_id` must be an SPDX id or `LicenseRef-<Something>`. `GET /v2/tag/license` lists the SPDX set; `GET /v2/tag/license/MIT` returns the text.
- Custom or proprietary licenses use `LicenseRef-...` plus `license_url`. Examples seen live: `LicenseRef-Polyform-Shield-1.0.0`, `LicenseRef-See-Terms-of-Use-in-Description`.
- "All Rights Reserved" is `LicenseRef-All-Rights-Reserved` on Modrinth. In `fabric.mod.json` the `license` field is free text. The repo currently uses `"All-Rights-Reserved"`; that is fine for Fabric but is not an SPDX id. Keep the two consistent: moderation rule 5.1 says the license must match "information elsewhere".
- The moderation "Invalid license link" issue fires if `license_url` does not lead directly to license text. A nag also warns if the URL is "not in allowlist" (known license hosts).

**Licenses that trigger a mandatory source check** (src: moderation `utils.ts` `licensesRequiringSource`). For project types `mod` and `plugin` these ids make the moderator prompt "Missing source code", whose suggested status is **rejected**:
`GPL-2.0(+/-only/-or-later)`, `GPL-3.0*`, `LGPL-2.1*`, `LGPL-3.0*`, `AGPL-3.0*`, `MPL-2.0`.
Fix it by filling in `source_url` (a public repo) or attaching a sources jar as an additional file with `file_type: "sources-jar"`. Datapacks and resource packs are exempt, because their source is the distributed file.

## License tradeoffs (for the owner's decision)

| License | Code reuse by others | Obligations for you on Modrinth | Fits |
|---|---|---|---|
| `MIT` | anyone, including closed forks; attribution only | none. Source not required (but recommended) | libraries, small mods, maximum adoption |
| `Apache-2.0` | like MIT plus a patent grant and NOTICE | none | Fabric API's choice |
| `LGPL-3.0-only` / `-or-later` | can be linked or used by any mod; changes to *your* files must stay open | **must provide source** (public repo or sources jar) or the project is rejected | mods you want to stay open without blocking closed addons |
| `MPL-2.0` | file-level copyleft | must provide source | similar to LGPL, simpler for Java |
| `GPL-3.0` | derivatives must be GPL | must provide source; also blocks closed addons and can conflict with ARR modpacks | strong copyleft |
| `CC0-1.0` | public domain dedication | none | datapacks and resource packs, templates (the Stonecutter template uses it) |
| `CC-BY-4.0` / `CC-BY-SA-4.0` | assets with attribution (SA: share-alike) | none | art, resource packs. Not recommended for code |
| `LicenseRef-All-Rights-Reserved` | no reuse without permission | none, but modpack authors must ask for permission to redistribute, which reduces inclusion in packs | when the owner wants control |

Modpack angle: Modrinth's 2026 modpack-permissions system asks pack authors for each file's license or permission basis. "The project's license allows redistribution" is one option. Under ARR every pack author needs explicit permission, but files that are hosted on Modrinth and referenced by URL in a `.mrpack` are not re-uploads. (src: Modrinth news "modpack permissions", 2026-06)

## Content rules and moderation (what actually gets rejected)

New projects start as **draft**. You submit for review (web UI "Submit for review"), and a moderator approves or rejects using a checklist. The checklist source is public in `modrinth/code/packages/moderation/src/data/messages/checklist/messages/**.md`. Rejection reasons that matter to us:

1. **Generative AI (rules §6, last modified 2026-08-13).**
   - "Projects cannot be entirely or primarily comprised of content created or derived from generative AI output."
   - You **must** apply the **"Contains AI-generated content"** content disclosure when "a substantial portion of the project's code is a product of AI output", when any assets are primarily AI output, when the design or functionality relies on generative AI, or when "any element of the project's page such as description or publishing relies on generative AI".
   - AI-generated **images** (gallery, icon, description images) are prohibited and may be removed.
   - Moderation template `rules/ai-generated.md` rejects with "we ask that you **do not resubmit**".
   - **This directly affects this repo (agent-written mods).** The owner must know this before publishing. Expect to need the disclosure, human-made icon and screenshots (real in-game screenshots are fine; they are not AI images), and substantial human authorship.
2. **Obfuscation** (`tech-review/misused-obfuscation.md`): allowed only for legal or licensing need, a critical user benefit, or protecting auth checks. Otherwise remove it and delete every obfuscated version. Never use ProGuard or similar.
3. **Source requested** (`tech-review/request-source*.md`): for binaries, natives, or anything suspicious. Can be shared privately with GitHub org `ModrinthModeration`. Moderators prefer "binary files ... built through transparent automation", which is a reason to publish from CI.
4. **License without source** (see `licenses-and-content-rules.md#licenses`).
5. **Malware** leads to indefinite rejection of all of the account's projects.
6. **Undisclosed data upload.** Rules §1.11: no uploading data to a remote server "without clear disclosure", including connections the user does not directly choose. Content disclosures include **Telemetry**, **External system interactions**, **Ads**, **Paid features**, **Photosensitivity**, **Derivative content**, **Archive** and **AI-generated content**. Disclosures are plain text or inline Markdown, with no HTML.
7. **Cheats** (§3): x-ray, aim assist, flight or speed, auto-PvP, dupes, or hiding mods from servers, unless there is a server-side opt-in. Advertising something as a "hack client" is rejected.
8. **Description** (§2.1–2.2): must say what the project does, why someone would download it, and any critical pre-download info.
   - It needs a plain-text version: no image-only descriptions, and no headers used as body text.
   - An English version is required.
   - No hyperbolic or misleading claims (`tech-review/unclear-misleading.md`).
9. **Metadata** (§5.1): correct loaders, game versions, environment, tags and license. Moderators have templates for each. List dependencies on **every** version (§5.6).
10. **Files** (§5.7, §5.8):
    - One primary file per version. Additional files are only for special purposes such as sources, dev or javadoc jars, or signatures.
    - Never put alternate variants of the content (e.g. a "lite" edition) in one project; each variant gets its own project. New versions must be a "linear upgrade".
    - Do not upload two files with the same name in one version (it creates duplicate primary entries).
    - Do not redistribute libraries you depend on (`versions/redist-libs.md`). Jar-in-jar of a small library is fine; shading all of Fabric API is not.
11. **Resource packs**: do not include an "excessive amount of unmodified assets from vanilla" (`versions/vanilla-assets.md`).
12. **Title**: just the name. **Summary**: short, unformatted, and without the title. The **slug** regex is `^[\w!@$()`.+,"\-']{3,64}$`.
13. **Reuploads**: need explicit permission; a fork must diverge substantially and credit the original.
