# Changelog

## 2.0.4 - 2026-08-28

- Add the `include_references` transformation parameter. References remain included by default; passing `false` omits the Crossref `citation_list`.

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
