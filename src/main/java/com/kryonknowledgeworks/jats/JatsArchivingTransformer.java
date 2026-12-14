package com.kryonknowledgeworks.jats;

import net.sf.saxon.s9api.Processor;
import net.sf.saxon.s9api.QName;
import net.sf.saxon.s9api.SaxonApiException;
import net.sf.saxon.s9api.Serializer;
import net.sf.saxon.s9api.XdmAtomicValue;
import net.sf.saxon.s9api.XdmValue;
import net.sf.saxon.s9api.Xslt30Transformer;
import net.sf.saxon.s9api.XsltExecutable;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.XMLReader;
import org.xml.sax.ext.DefaultHandler2;
import org.xml.sax.helpers.XMLFilterImpl;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.sax.SAXSource;
import javax.xml.transform.stream.StreamSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Converts JATS Journal Publishing DTD v1.1, v1.2 and v1.3 articles to the Journal Archiving and
 * Interchange DTD of the same version, using the packaged {@code jats-publishing-to-archiving.xsl}.
 *
 * <p>The input DOCTYPE is read before the transformation and passed to the stylesheet, because XSLT
 * cannot see it. External DTDs are never loaded. A named entity that is only declared in the external
 * DTD (for example {@code &nbsp;}) is therefore rejected instead of being silently dropped; use
 * numeric character references in such documents.
 *
 * <p>Instances are thread-safe and should be reused: the stylesheet is compiled once.
 */
public final class JatsArchivingTransformer {
    private static final String STYLESHEET = "/xslt/jats-publishing-to-archiving.xsl";
    private static final System.Logger LOG = System.getLogger(JatsArchivingTransformer.class.getName());

    private final Processor processor;
    private final XsltExecutable executable;

    /** Compiles the packaged Publishing-to-Archiving stylesheet. */
    public JatsArchivingTransformer() {
        try {
            processor = new Processor(false);
            URL resource = JatsArchivingTransformer.class.getResource(STYLESHEET);
            if (resource == null) {
                throw new IllegalStateException("Packaged stylesheet is missing: " + STYLESHEET);
            }
            executable = processor.newXsltCompiler().compile(new StreamSource(resource.toExternalForm()));
        } catch (SaxonApiException e) {
            throw new IllegalStateException("Packaged stylesheet does not compile", e);
        }
    }

    /**
     * Converts a Journal Publishing article to Journal Archiving and Interchange, detecting the JATS
     * version and DTD variant from the input.
     *
     * @param publishingXml input JATS Journal Publishing article
     * @param archivingXml destination file; written only if the conversion succeeds
     * @throws IOException if the input cannot be read or parsed safely, or the output cannot be written
     * @throws SaxonApiException if the input is not a supported JATS Publishing article
     */
    public void transform(Path publishingXml, Path archivingXml) throws IOException, SaxonApiException {
        transform(publishingXml, archivingXml, Map.of());
    }

    /**
     * Converts a Journal Publishing article using explicit stylesheet parameters.
     *
     * <p>Supported parameters: {@code dtd_version} (1.1, 1.2 or 1.3), {@code dtd_variant} (base,
     * mathml3, oasis or oasis-mathml3) and {@code doctype_system} (system identifier to write in the
     * output DOCTYPE). All default to values detected from the input.
     *
     * @param publishingXml input JATS Journal Publishing article
     * @param archivingXml destination file; written only if the conversion succeeds
     * @param parameters stylesheet parameter names and string values
     * @throws IOException if the input cannot be read or parsed safely, or the output cannot be written
     * @throws SaxonApiException if the input is not a supported JATS Publishing article
     */
    public void transform(Path publishingXml, Path archivingXml, Map<String, String> parameters)
            throws IOException, SaxonApiException {
        Path input = publishingXml.toAbsolutePath().normalize();
        Path output = archivingXml.toAbsolutePath().normalize();
        if (!Files.isRegularFile(input)) {
            throw new IOException("JATS input does not exist: " + input);
        }
        if (Files.exists(output) && Files.isSameFile(input, output)) {
            throw new IOException("Output must not overwrite the input: " + output);
        }
        Path directory = output.getParent();
        if (directory != null) {
            Files.createDirectories(directory);
        }

        Doctype doctype = Doctype.read(input);
        Map<QName, XdmValue> stylesheetParameters = new LinkedHashMap<>();
        stylesheetParameters.put(new QName("source_public_id"), new XdmAtomicValue(doctype.publicId()));
        stylesheetParameters.put(new QName("source_system_id"), new XdmAtomicValue(doctype.systemId()));
        parameters.forEach((name, value) -> stylesheetParameters.put(new QName(name), new XdmAtomicValue(value)));

        Path temporary = Files.createTempFile(directory, output.getFileName() + ".", ".tmp");
        try {
            try (InputStream in = Files.newInputStream(input);
                 OutputStream out = Files.newOutputStream(temporary)) {
                Xslt30Transformer transformer = executable.load30();
                transformer.setStylesheetParameters(stylesheetParameters);
                transformer.setMessageHandler(message -> {
                    if (!message.isTerminate()) {
                        LOG.log(System.Logger.Level.WARNING, input.getFileName() + ": " + message.getStringValue());
                    }
                });
                Serializer serializer = processor.newSerializer(out);
                transformer.transform(secureSource(input, in), serializer);
            }
            moveIntoPlace(temporary, output);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void moveIntoPlace(Path temporary, Path output) throws IOException {
        try {
            Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static XMLReader secureReader() throws IOException {
        try {
            // The JDK's own parser, so behaviour does not depend on which parser is on the classpath.
            SAXParserFactory factory = SAXParserFactory.newDefaultInstance();
            factory.setNamespaceAware(true);
            XMLReader reader = factory.newSAXParser().getXMLReader();
            reader.setFeature("http://xml.org/sax/features/external-general-entities", false);
            reader.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            reader.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            return reader;
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Unable to configure secure XML parser", e);
        }
    }

    private static SAXSource secureSource(Path path, InputStream stream) throws IOException {
        InputSource inputSource = new InputSource(stream);
        inputSource.setSystemId(path.toUri().toString());
        return new SAXSource(new RejectSkippedEntities(secureReader()), inputSource);
    }

    /** Fails on general entities the parser could not expand, instead of dropping their text. */
    private static final class RejectSkippedEntities extends XMLFilterImpl {
        private Locator locator;

        RejectSkippedEntities(XMLReader parent) {
            super(parent);
        }

        @Override
        public void setDocumentLocator(Locator locator) {
            this.locator = locator;
            super.setDocumentLocator(locator);
        }

        @Override
        public void skippedEntity(String name) throws SAXException {
            if (name.startsWith("%")) {
                super.skippedEntity(name);
                return;
            }
            throw new SAXParseException("Entity '&" + name + ";' is declared only in the external DTD, which is not"
                    + " loaded; replace it with a numeric character reference so its text is not lost", locator);
        }
    }

    /** The input's DOCTYPE identifiers; empty strings when absent. */
    private record Doctype(String publicId, String systemId) {
        static Doctype read(Path input) throws IOException {
            DoctypeHandler handler = new DoctypeHandler();
            try (InputStream in = Files.newInputStream(input)) {
                XMLReader reader = secureReader();
                reader.setContentHandler(handler);
                reader.setProperty("http://xml.org/sax/properties/lexical-handler", handler);
                InputSource source = new InputSource(in);
                source.setSystemId(input.toUri().toString());
                reader.parse(source);
            } catch (PrologRead done) {
                // Stopped at the root element: the prolog is all that is needed.
            } catch (SAXException e) {
                throw new IOException("Unable to parse " + input + ": " + e.getMessage(), e);
            }
            return new Doctype(handler.publicId, handler.systemId);
        }
    }

    private static final class DoctypeHandler extends DefaultHandler2 {
        private String publicId = "";
        private String systemId = "";

        @Override
        public void startDTD(String name, String publicId, String systemId) {
            this.publicId = publicId == null ? "" : publicId;
            this.systemId = systemId == null ? "" : systemId;
        }

        @Override
        public void startElement(String uri, String localName, String qName, Attributes attributes)
                throws SAXException {
            throw new PrologRead();
        }
    }

    private static final class PrologRead extends SAXException {
        private static final long serialVersionUID = 1L;

        PrologRead() {
            super("prolog read", null);
        }
    }
}
