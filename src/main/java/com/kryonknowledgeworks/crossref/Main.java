package com.kryonknowledgeworks.crossref;

import com.kryonknowledgeworks.jats.JatsArchivingTransformer;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Command-line entry point for the executable {@code all} JAR. */
public final class Main {
    private Main() {}

    /**
     * Runs one transformation (JATS to Crossref, or JATS Publishing to Archiving) from command-line arguments.
     *
     * @param args CLI options; use {@code --help} to display usage
     */
    public static void main(String[] args) {
        try {
            Arguments parsed = Arguments.parse(args);
            if (parsed.help) {
                printUsage();
                return;
            }
            if (parsed.target == Target.ARCHIVING) {
                new JatsArchivingTransformer().transform(parsed.input, parsed.output, parsed.parameters);
            } else {
                new CrossrefTransformer().transform(parsed.input, parsed.metadata, parsed.output, parsed.parameters);
            }
            System.out.println("Created " + parsed.output.toAbsolutePath().normalize());
        } catch (Exception e) {
            System.err.println("Transformation failed: " + e.getMessage());
            System.exit(2);
        }
    }

    private static void printUsage() {
        System.out.println("""
                Usage:
                  JATS to Crossref deposit (default target):
                  java -jar jats-crossref-transformer-*-all.jar \\
                    --input article.xml --meta metadata.xml --output deposit.xml \\
                    [--param metadata_precedence=meta-first] [--param require_issn=false]

                  JATS Journal Publishing (v1.1, v1.2, v1.3) to Journal Archiving and Interchange:
                  java -jar jats-crossref-transformer-*-all.jar --target archiving \\
                    --input publishing.xml --output archiving.xml [--param dtd_version=1.3]

                Crossref parameters:
                  metadata_precedence  meta-first (default) or jats-first
                  require_issn         true to fail when neither source contains an ISSN
                  ignore_issn          legacy compatibility alias (false means ISSN is required)
                  emit_free_to_read    true only when content should explicitly be marked free to read
                  include_references   false to omit references; true by default

                Archiving parameters (all detected from the input by default):
                  dtd_version          1.1, 1.2 or 1.3
                  dtd_variant          base, mathml3, oasis or oasis-mathml3
                  doctype_system       system identifier for the output DOCTYPE (default: official NLM URL)
                """);
    }

    private enum Target { CROSSREF, ARCHIVING }

    private static final class Arguments {
        private Target target = Target.CROSSREF;
        private Path input;
        private Path metadata;
        private Path output;
        private boolean help;
        private final Map<String, String> parameters = new LinkedHashMap<>();

        private static Arguments parse(String[] args) {
            Arguments result = new Arguments();
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--help", "-h" -> result.help = true;
                    case "--target" -> result.target = target(value(args, ++i, "--target"));
                    case "--input" -> result.input = Path.of(value(args, ++i, "--input"));
                    case "--meta" -> result.metadata = Path.of(value(args, ++i, "--meta"));
                    case "--output" -> result.output = Path.of(value(args, ++i, "--output"));
                    case "--param" -> {
                        String assignment = value(args, ++i, "--param");
                        int separator = assignment.indexOf('=');
                        if (separator < 1) {
                            throw new IllegalArgumentException("--param must be name=value");
                        }
                        result.parameters.put(assignment.substring(0, separator), assignment.substring(separator + 1));
                    }
                    default -> throw new IllegalArgumentException("Unknown argument: " + args[i]);
                }
            }
            if (result.help) {
                return result;
            }
            if (result.target == Target.ARCHIVING) {
                if (result.input == null || result.output == null) {
                    throw new IllegalArgumentException("--input and --output are required; use --help for usage");
                }
                if (result.metadata != null) {
                    throw new IllegalArgumentException("--meta is not used with --target archiving");
                }
            } else if (result.input == null || result.metadata == null || result.output == null) {
                throw new IllegalArgumentException("--input, --meta, and --output are required; use --help for usage");
            }
            return result;
        }

        private static Target target(String value) {
            return switch (value) {
                case "crossref" -> Target.CROSSREF;
                case "archiving" -> Target.ARCHIVING;
                default -> throw new IllegalArgumentException("--target must be crossref or archiving");
            };
        }

        private static String value(String[] args, int index, String option) {
            if (index >= args.length) {
                throw new IllegalArgumentException("Missing value for " + option);
            }
            return args[index];
        }
    }
}
