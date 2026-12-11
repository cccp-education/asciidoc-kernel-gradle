// Root build — asciidoc-kernel-gradle (article 0124).
// Container / consumer-facing root: no business logic here.
// The N1 library is the independent build in asciidoc-kernel-plugin/:
//
//   cd asciidoc-kernel-plugin
//   ./gradlew build               # compile + tests
//   ./gradlew publishToMavenLocal # consume it from a consumer root
//
// Consumers depend on `education.cccp:asciidoc-kernel:0.1.0` (Maven Central).
// See README.md.
