# Provenance, copyright and release gate

This policy reduces risk; it cannot guarantee that a complaint or takedown will never occur and is not legal advice.

## Non-negotiable rules
1. Prefer original code written for this repository. Do not copy a repository, app, APK, ZIP, icon pack, database, documentation, firmware or asset merely because it is publicly downloadable.
2. A public URL, GitHub visibility, README badge, package name or store listing is not permission to copy or redistribute.
3. Pin the exact upstream URL and immutable commit/tag. Record authors, copyright notices, full licence, dependencies and modifications.
4. Review assets separately: logos, screenshots, fonts, sound, datasets, device databases, firmware and sample files may have different rights from source code.
5. Never relicense upstream work. Preserve original licence files, copyright notices, attribution and NOTICE material.
6. Do not commit or distribute APK/AAR/JAR/ZIP/firmware/database/media unless exact contents and redistribution rights are documented.
7. Never invent an author, copyright year, licence, permission grant, source commit or review result. Use review_required until evidence exists.
8. Keep a modification record and preserve evidence: source URLs, commit IDs, licence copies, permission emails, review notes and release checksums.
9. Open-source copyright permission is not trademark permission. Do not imply endorsement or appropriate another project's branding.

## Release statuses
- approved: exact source, rights holder/permission, licence and notices reviewed by a named maintainer.
- review_required: incomplete or unverified; not eligible for release.
- external_reference_only: link to upstream only; no mirroring, bundling or repackaging permission is implied.
- blocked: known rights conflict, incompatible terms or unresolved complaint; exclude it.

The manifest is provenance/manifest.json. Release-mode validation fails closed if any shipped path is not mapped and approved.

## Before adding a module
- Add a manifest entry before adding code or binary files.
- Identify every upstream component and exact immutable revision.
- Read the full licence and check compatibility with intended distribution.
- Preserve copyright, licence and NOTICE files.
- Review non-code assets and dependencies independently.
- Obtain written permission from the actual rights holder when needed and retain it privately.
- Have a second reviewer inspect provenance evidence where practical.

## Before publishing
Run:
```bash
python scripts/check_provenance.py --mode repository
python scripts/check_provenance.py --mode release
```

Generate an SBOM for the exact build (for example, CycloneDX), archive dependency lockfiles and retain checksums. Re-run checks against actual APK/AAB/ZIP contents, not only source.

A passing automated check validates metadata completeness, not the truth of a permission claim. A human must inspect the evidence.

## Copyright complaint handling
- Preserve the notice, affected URLs, commit IDs, release artifacts and correspondence.
- Temporarily disable distribution of the specifically challenged material while facts are checked.
- Identify the exact claimed work and compare it with the alleged material and licence/permission evidence.
- Do not retaliate, threaten the claimant, delete evidence or make unsupported legal assertions.
- Contact the rights holder or a qualified lawyer if ownership, licence scope or jurisdiction is disputed.
- Use GitHub's official appeal/counter-notice process only when facts support it and after understanding legal consequences. A counter-notice is a legal declaration, not a routine support ticket.
- Do not republish removed material or create mirrors to evade a valid takedown.

## Repository governance
Enable branch protection/rulesets for main: require pull requests, require the provenance/release-gate status check, require approval, dismiss stale approvals, require conversation resolution, block force pushes/deletion and restrict bypasses. Require signed commits if practical. An administrator must enable these settings in GitHub; a workflow file alone cannot enforce them.
