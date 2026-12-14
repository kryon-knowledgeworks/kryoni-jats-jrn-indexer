# JATS to Crossref transformer

This repository is the single versioned owner of the JATS-to-Crossref 5.5.0 transformation. It packages the canonical XSLT with SaxonJ-HE behind a Java API and an executable CLI. Consumer projects depend on a released Maven version; they do not copy or rename the stylesheet.

## Why one stylesheet

The supplied `_web.xsl` and `_web1.xsl` files are forks, not cleanly separated formats. The canonical stylesheet starts from the newer fork, restores JATS ISSN fallback and ORCID normalization, and exposes the actual project choices as parameters:

| Parameter | Default | Purpose |
|---|---|---|
| `metadata_precedence` | `meta-first` | Use `meta-first` for current journal/DB values or `jats-first` for source-document values. |
| `require_issn` | `false` | Fail instead of omitting ISSN when neither source supplies one. |
| `ignore_issn` | `true` | Compatibility alias for old callers; `false` requires an ISSN. |
| `emit_free_to_read` | `false` | Explicitly emit the separate Crossref free-to-read access indicator. |
| `include_references` | `true` | Set to `false` to omit the `citation_list` and all references from the deposit. |

Add a second XSLT only if a consumer has a genuinely different output contract (for example, another Crossref schema generation). In that case, make it a thin named profile that imports shared modules—never `web2`, `final`, or copied files.

## Build and run

Requirements: JDK 17+ and Maven 3.9+.

```shell
mvn clean verify
java -jar target/jats-crossref-transformer-2.0.5-all.jar \
  --input article.xml \
  --meta metadata.xml \
  --output crossref.xml \
  --param metadata_precedence=meta-first \
  --param require_issn=false \
  --param include_references=true
```

`mvn verify` validates generated output against Crossref's official XSD 1.1 schema at `https://data.crossref.org/schemas/crossref5.5.0.xsd`; the test therefore requires network access.

The XML reader permits the JATS `DOCTYPE` but disables loading external DTDs and entities, so transformations do not depend on a machine-local DTD and do not fetch arbitrary external resources from the input document.

## JATS Publishing to Archiving

The same artifact converts JATS Journal Publishing DTD v1.1, v1.2 and v1.3 articles to the Journal Archiving and Interchange DTD of the same version, using `src/main/resources/xslt/jats-publishing-to-archiving.xsl`.

```shell
java -jar target/jats-crossref-transformer-2.1.0-SNAPSHOT-all.jar --target archiving \
  --input publishing.xml --output archiving.xml
```

```java
new JatsArchivingTransformer().transform(Path.of("publishing.xml"), Path.of("archiving.xml"));
```

What the conversion changes, established by comparing the content models of all twelve official DTD pairs (base, MathML3, OASIS Tables, OASIS Tables with MathML3, for each of v1.1, v1.2 and v1.3):

- **DOCTYPE**: replaced with the Archiving DTD of the same version and variant, for example `-//NLM//DTD JATS (Z39.96) Journal Archiving and Interchange DTD v1.3 20210610//EN` with `https://jats.nlm.nih.gov/archiving/1.3/JATS-archivearticle1-3.dtd`.
- **`ack`**: the only element whose Publishing content is not accepted by Archiving. Publishing allows `object-id` (1.3), `abstract`, `kwd-group` and `subj-group` (1.3) directly in `ack`; they are moved unchanged into a leading `ack/sec-meta`, which Archiving defines for exactly these elements.
- **Everything else** is an identity copy. Every other element, attribute and attribute value allowed by Publishing is also allowed by Archiving (Archiving's attribute types are equal or looser, such as `CDATA` instead of an enumeration). Output is not re-indented, so mixed-content whitespace, comments, processing instructions and namespace declarations are preserved.

The version and variant come from the input DOCTYPE, or from `article/@dtd-version` (plus OASIS table detection) when there is no DOCTYPE. Optional parameters override them:

| Parameter | Default | Purpose |
|---|---|---|
| `dtd_version` | detected | `1.1`, `1.2` or `1.3`. |
| `dtd_variant` | detected | `base`, `mathml3`, `oasis` or `oasis-mathml3`. |
| `doctype_system` | official NLM URL | System identifier for the output DOCTYPE, for example a local catalog path. |

Inputs with any other DOCTYPE (NLM 2.x/3.0, JATS 1.0, Authoring) or a version that cannot be determined are rejected. Input that already uses the Archiving DTD is copied unchanged with a warning. Because external DTDs are not loaded, a named entity defined only in the JATS DTD (such as `&nbsp;`) is rejected rather than silently dropped; use numeric character references. Likewise, namespace prefixes such as `xlink:` must be declared in the document. When running the stylesheet in another XSLT processor, pass the input DOCTYPE as `source_public_id` / `source_system_id`, because XSLT cannot read it.

`mvn verify` validates each test fixture against the official Publishing DTD and the converted output against the official Archiving DTD, downloading the DTD modules from `jats.nlm.nih.gov`.

## Consume from another Maven project

First install a snapshot locally while developing:

```shell
mvn install
```

Then use the artifact from the consumer:

```xml
<dependency>
  <groupId>com.kryoni</groupId>
  <artifactId>jats-crossref-transformer</artifactId>
  <version>2.0.5</version>
</dependency>
```

```java
new CrossrefTransformer().transform(
    Path.of("article.xml"),
    Path.of("metadata.xml"),
    Path.of("crossref.xml"),
    Map.of(
        "metadata_precedence", "meta-first",
        "include_references", "false"));
```

Released versions are published to Maven Central. Consumers need no repository declaration or authentication; Maven Central is part of Maven's default repository configuration. See [Publishing](docs/PUBLISHING.md) for the maintainer release procedure.

## Versioning and maintenance

- Use semantic versions for this artifact. Bug-compatible mapping fixes are patches; new optional mapping features are minors; output-breaking changes or a schema-generation change are majors.
- Pin consumer projects to a released version. Avoid `LATEST`, version ranges, and direct XSL filesystem paths.
- Change the XSLT and its tests in the same pull request. `mvn verify` compiles the stylesheet and runs transformation tests.
- Reference DOIs are discovered in nested `pub-id` or `ext-link` structures and normalized from resolver URLs or `doi:` prefixes to bare DOI values.
- License mapping selects either metadata or JATS according to `metadata_precedence`, deduplicates identical entries, and emits one `license_ref` per distinct license/application tuple. Open-access licenses do not implicitly emit the separate `free_to_read` indicator.
- Tag releases (`v1.0.0`) and retain `SNAPSHOT` only on active development branches.
- The project, including its canonical stylesheet, is released by Kryon Knowledge Works under the MIT License. SaxonJ-HE remains separately licensed under MPL-2.0.

The Crossref output uses schema `5.5.0`. Treat future Crossref schema upgrades as intentional, tested releases rather than silently changing them with a Saxon upgrade.
