# Copyright and attribution checklist

Complete for every new module, imported file, dependency, asset or release.

## Source and ownership
- [ ] I wrote this material myself, or identified the actual upstream author and rights holder.
- [ ] I recorded the source URL and immutable commit, tag or version.
- [ ] I checked file history and retained existing copyright notices.
- [ ] I recorded material modifications.
- [ ] I did not copy code from tutorials, pastes, generated answers or repositories without checking provenance and licence.

## Licence and permissions
- [ ] I read the complete licence, not just a badge or metadata field.
- [ ] The licence permits intended use, modification and redistribution.
- [ ] Required licence, attribution and NOTICE files are preserved.
- [ ] Additional permissions are documented and retained.
- [ ] Patent, trademark, attribution, source-offer and copyleft obligations are checked where applicable.
- [ ] I did not assume a source-code licence covers third-party assets.

## Dependencies and assets
- [ ] Runtime, build, test and transitive dependencies are inventoried.
- [ ] Icons, fonts, screenshots, images, audio, video, datasets, firmware, protocol databases and sample files have separate provenance records.
- [ ] No APK/AAR/JAR/ZIP/binary is bundled without verified redistribution rights.
- [ ] Secrets, private user data and unrelated files are excluded.

## Release
- [ ] provenance/manifest.json is complete and accurate.
- [ ] python scripts/check_provenance.py --mode release passes.
- [ ] Exact release artifact inspected and checksum recorded.
- [ ] SBOM and required notices are included.
- [ ] A maintainer reviewed the evidence; automated checks are not legal clearance.

If any answer is unknown, keep the item review_required and do not release it.
