# Bundled Android library modules

Place each feature in its own directory under this folder. Each feature must be a Gradle Android library project, with a unique namespace and no applicationId.

The host app includes selected projects from this directory using Gradle project paths. See [the architecture guide](../docs/bundled-module-architecture.md).

Do not place runtime ZIPs, APKs, DEX/JAR files or scripts here. A feature is not considered implemented merely because a Gradle skeleton exists; it must include real feature code, tests, licence/provenance and host integration.
