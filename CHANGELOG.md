# Changelog

## 2.1.0 - Unreleased

- Add a JATS Journal Publishing (v1.1, v1.2, v1.3) to Journal Archiving and Interchange converter: `jats-publishing-to-archiving.xsl`, the `com.kryonknowledgeworks.jats.JatsArchivingTransformer` API, and `--target archiving` on the CLI.
- The converter replaces the DOCTYPE with the Archiving DTD of the same version and variant (base, MathML3, OASIS Tables, OASIS Tables with MathML3) and moves the Publishing-only `ack` children (`object-id`, `abstract`, `kwd-group`, `subj-group`) into `ack/sec-meta`; all other content is copied unchanged.

## 2.0.3 - 2026-08-27

- Supply the signing-key passphrase through Maven GPG's supported environment variable during Central releases.

## 2.0.2 - 2026-08-27

- Publish the Maven artifact under the verified `com.kryoni` namespace.

## 2.0.1 - 2026-08-26

- Deposit JATS affiliations and identify corresponding authors using Crossref 5.5 contributor metadata.
- Preserve translated titles and abstracts.
- Retain complete citation text, including source URLs, coauthors, editors, ending pages, publishers, and year suffixes, while continuing to emit supported structured citation fields.
- Use stable citation keys, scope citation ISSNs to their own references, remove empty component lists, and correctly map recognized archive locations.

## 2.0.0 - 2026-08-18

- Upgrade generated deposits from Crossref schema 4.3.6 to 5.5.0.
- Validate transformation tests against the official Crossref 5.5.0 XSD 1.1 schema.
- Use the `similarity-check` crawler identifier for current deposits.
- Preserve the expanded Crossref contributor-role vocabulary supported by 5.5.0.

This is a major release because the output namespace and schema contract changed.

## 1.0.0

- Initial centralized Saxon-based JATS-to-Crossref transformer.
