package com.kryonknowledgeworks.jats;

import net.sf.saxon.s9api.SaxonApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JatsArchivingTransformerTest {
    @TempDir
    Path temp;

    @Test
    void convertsPublishing13AndMovesAckMetadataIntoSecMeta() throws Exception {
        Path input = temp.resolve("publishing.xml");
        Path output = temp.resolve("archiving.xml");
        Files.writeString(input, """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE article PUBLIC "-//NLM//DTD JATS (Z39.96) Journal Publishing DTD v1.3 20210610//EN"
                  "https://jats.nlm.nih.gov/publishing/1.3/JATS-journalpublishing1-3.dtd">
                <article dtd-version="1.3"><back><ack><label>Acknowledgments</label><abstract><p>Grant support</p></abstract><kwd-group><kwd>funding</kwd></kwd-group><p>Thank you.</p></ack></back></article>
                """);

        new JatsArchivingTransformer().transform(input, output);

        String result = Files.readString(output);
        assertTrue(result.contains("Journal Archiving and Interchange DTD v1.3 20210610//EN"));
        assertTrue(result.contains("https://jats.nlm.nih.gov/archiving/1.3/JATS-archivearticle1-3.dtd"));
        assertTrue(result.contains("<sec-meta><abstract><p>Grant support</p></abstract><kwd-group><kwd>funding</kwd></kwd-group></sec-meta>"));
        assertTrue(result.contains("<label>Acknowledgments</label>"));
        assertTrue(result.contains("<p>Thank you.</p>"));
    }

    @Test
    void supportsExplicitVersionAndVariantWithoutADoctype() throws Exception {
        Path input = temp.resolve("publishing-no-doctype.xml");
        Path output = temp.resolve("archiving-mathml.xml");
        Files.writeString(input, "<article><front/><body/></article>");

        new JatsArchivingTransformer().transform(input, output,
                Map.of("dtd_version", "1.1", "dtd_variant", "mathml3"));

        String result = Files.readString(output);
        assertTrue(result.contains("Journal Archiving and Interchange DTD with MathML3 v1.1 20151215//EN"));
        assertTrue(result.contains("https://jats.nlm.nih.gov/archiving/1.1/JATS-archivearticle1-mathml3.dtd"));
    }

    @Test
    void rejectsUnsupportedJatsVersions() throws Exception {
        Path input = temp.resolve("publishing-unsupported.xml");
        Path output = temp.resolve("archiving.xml");
        Files.writeString(input, "<article dtd-version=\"1.0\"><front/><body/></article>");

        assertThrows(SaxonApiException.class,
                () -> new JatsArchivingTransformer().transform(input, output));
    }
}
