<?xml version="1.0" encoding="UTF-8"?>
<!--
  JATS Journal Publishing DTD (v1.1, v1.2, v1.3) to
  JATS Journal Archiving and Interchange DTD (same version) conversion.

  Copyright (c) Kryon Knowledge Works. Released under the MIT License.

  What changes
  ============
  The Archiving tag set accepts every element and attribute the Publishing tag set
  defines, with one exception, verified by comparing the content models of all twelve
  official DTD pairs (base, MathML3, OASIS Tables, OASIS Tables with MathML3; each for
  v1.1, v1.2 and v1.3):

    * Publishing <ack> may contain object-id (1.3), abstract, kwd-group and
      subj-group (1.3) directly. Archiving <ack> does not allow those children, but
      it does allow <sec-meta>, which accepts exactly those elements. They are moved,
      unchanged and in document order, into a new <ack>/<sec-meta>.

  Everything else is an identity copy: text, whitespace, comments, processing
  instructions, attributes and namespace declarations are preserved. Output is not
  re-indented, because indentation can change the meaning of mixed content.

  The DOCTYPE is replaced with the Archiving DTD of the same version and variant.

  Parameters
  ==========
  source_public_id  Public identifier of the input DOCTYPE. XSLT cannot see the DOCTYPE,
                    so the Java API supplies it automatically; set it yourself when
                    running this stylesheet in another XSLT processor.
  source_system_id  System identifier of the input DOCTYPE (used when there is no public id).
  dtd_version       Override the detected version: 1.1, 1.2 or 1.3.
                    Default: from the DOCTYPE, otherwise from /article/@dtd-version.
  dtd_variant       Override the detected DTD variant: base, mathml3, oasis or oasis-mathml3.
                    Default: from the DOCTYPE, otherwise oasis when OASIS tables are present,
                    otherwise base.
  doctype_system    System identifier to write in the output DOCTYPE, for example a local
                    catalog path. Default: the official https://jats.nlm.nih.gov/ URL.
-->
<xsl:stylesheet version="3.0"
                xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
                xmlns:xs="http://www.w3.org/2001/XMLSchema"
                xmlns:map="http://www.w3.org/2005/xpath-functions/map"
                xmlns:j2a="urn:kryoni:jats-publishing-to-archiving"
                exclude-result-prefixes="#all">

  <xsl:output method="xml" encoding="UTF-8" indent="no"/>

  <!-- Identity copy for everything not handled explicitly below. -->
  <xsl:mode on-no-match="shallow-copy"/>

  <xsl:param name="source_public_id" as="xs:string" select="''"/>
  <xsl:param name="source_system_id" as="xs:string" select="''"/>
  <xsl:param name="dtd_version" as="xs:string" select="''"/>
  <xsl:param name="dtd_variant" as="xs:string" select="''"/>
  <xsl:param name="doctype_system" as="xs:string" select="''"/>

  <!-- ===================================================================== -->
  <!-- Official DTD identifiers                                               -->
  <!-- ===================================================================== -->

  <xsl:variable name="release-dates" as="map(xs:string, xs:string)"
                select="map{ '1.1': '20151215', '1.2': '20190208', '1.3': '20210610' }"/>

  <xsl:variable name="variant-labels" as="map(xs:string, xs:string)"
                select="map{
                          'base': '',
                          'mathml3': ' with MathML3',
                          'oasis': ' with OASIS Tables',
                          'oasis-mathml3': ' with OASIS Tables with MathML3' }"/>

  <xsl:variable name="PUBLISHING" as="xs:string" select="'Publishing'"/>
  <xsl:variable name="ARCHIVING" as="xs:string" select="'Archiving and Interchange'"/>

  <xsl:variable name="OASIS-NS" as="xs:string" select="'http://docs.oasis-open.org/ns/oasis-exchange/table'"/>

  <!-- Public identifier, e.g. "-//NLM//DTD JATS (Z39.96) Journal Archiving and Interchange DTD with MathML3 v1.3 20210610//EN". -->
  <xsl:function name="j2a:public-id" as="xs:string">
    <xsl:param name="tag-set" as="xs:string"/>
    <xsl:param name="version" as="xs:string"/>
    <xsl:param name="variant" as="xs:string"/>
    <xsl:sequence select="concat('-//NLM//DTD JATS (Z39.96) Journal ', $tag-set, ' DTD',
                                 $variant-labels($variant), ' v', $version, ' ',
                                 $release-dates($version), '//EN')"/>
  </xsl:function>

  <!-- Official system identifier, e.g. "https://jats.nlm.nih.gov/archiving/1.3/JATS-archivearticle1-3-mathml3.dtd". -->
  <xsl:function name="j2a:archiving-system-id" as="xs:string">
    <xsl:param name="version" as="xs:string"/>
    <xsl:param name="variant" as="xs:string"/>
    <xsl:variable name="stem" select="if (starts-with($variant, 'oasis')) then 'JATS-archive-oasis-article' else 'JATS-archivearticle'"/>
    <xsl:variable name="number" select="if ($version = '1.3') then '1-3' else '1'"/>
    <xsl:variable name="mathml" select="if (ends-with($variant, 'mathml3')) then '-mathml3' else ''"/>
    <xsl:sequence select="concat('https://jats.nlm.nih.gov/archiving/', $version, '/', $stem, $number, $mathml, '.dtd')"/>
  </xsl:function>

  <xsl:function name="j2a:fail" as="empty-sequence()">
    <xsl:param name="code" as="xs:string"/>
    <xsl:param name="description" as="xs:string"/>
    <xsl:sequence select="error(QName('urn:kryoni:jats-publishing-to-archiving', 'j2a:' || $code), $description)"/>
  </xsl:function>

  <!-- ===================================================================== -->
  <!-- Source detection                                                       -->
  <!-- ===================================================================== -->

  <xsl:variable name="known-public-ids" as="map(xs:string, xs:string)*"
                select="for $tag-set in ($PUBLISHING, $ARCHIVING),
                            $version in map:keys($release-dates),
                            $variant in map:keys($variant-labels)
                        return map{ 'id': j2a:public-id($tag-set, $version, $variant),
                                    'tag-set': $tag-set, 'version': $version, 'variant': $variant }"/>

  <xsl:variable name="public-id" as="xs:string" select="normalize-space($source_public_id)"/>
  <xsl:variable name="system-id" as="xs:string" select="normalize-space($source_system_id)"/>

  <xsl:variable name="from-public-id" as="map(xs:string, xs:string)?"
                select="$known-public-ids[?id = $public-id][1]"/>

  <!-- File name of a system identifier such as ".../publishing/1.2/JATS-journalpublishing-oasis-article1-mathml3.dtd". -->
  <xsl:variable name="system-file-pattern" as="xs:string"
                select="'^JATS-(journalpublishing|journalpublishing-oasis-article|archivearticle|archive-oasis-article)1(-3)?(-mathml3)?\.dtd$'"/>
  <xsl:variable name="system-file" as="xs:string" select="replace($system-id, '^.*[/\\]', '')"/>

  <xsl:variable name="from-system-id" as="map(xs:string, xs:string)?">
    <xsl:if test="$public-id = '' and matches($system-file, $system-file-pattern)">
      <xsl:variable name="stem" select="replace($system-file, $system-file-pattern, '$1')"/>
      <xsl:sequence select="map{
          'tag-set': if (starts-with($stem, 'journalpublishing')) then $PUBLISHING else $ARCHIVING,
          'version': if (replace($system-file, $system-file-pattern, '$2') = '-3') then '1.3'
                     else string((for $v in ('1.1', '1.2') return $v[contains($system-id, '/' || $v || '/')])[1]),
          'variant': string-join((if (contains($stem, 'oasis')) then 'oasis' else (),
                                  if (replace($system-file, $system-file-pattern, '$3') != '') then 'mathml3' else ()), '-')
                     ! (if (. = '') then 'base' else .) }"/>
    </xsl:if>
  </xsl:variable>

  <xsl:variable name="detected" as="map(xs:string, xs:string)?" select="($from-public-id, $from-system-id)[1]"/>
  <xsl:variable name="attribute-version" as="xs:string?" select="/article/@dtd-version[normalize-space()] ! normalize-space()"/>
  <xsl:variable name="detected-version" as="xs:string?" select="$detected?version[. != '']"/>

  <xsl:variable name="version" as="xs:string?"
                select="(normalize-space($dtd_version)[. != ''], $detected-version, $attribute-version)[1]"/>

  <xsl:variable name="variant" as="xs:string"
                select="(normalize-space($dtd_variant)[. != ''],
                         $detected?variant,
                         if (exists(//*[namespace-uri() = $OASIS-NS])) then 'oasis' else 'base')[1]"/>

  <!-- ===================================================================== -->
  <!-- Document                                                               -->
  <!-- ===================================================================== -->

  <xsl:template match="/">
    <xsl:call-template name="validate-source"/>
    <xsl:result-document doctype-public="{j2a:public-id($ARCHIVING, $version, $variant)}"
                         doctype-system="{if (normalize-space($doctype_system) != '') then normalize-space($doctype_system)
                                          else j2a:archiving-system-id($version, $variant)}">
      <xsl:apply-templates/>
    </xsl:result-document>
  </xsl:template>

  <xsl:template name="validate-source">
    <xsl:if test="not(exists(/article))">
      <xsl:sequence select="j2a:fail('not-an-article',
          'The root element must be a no-namespace &lt;article&gt;, found &lt;' || name(/*) || '&gt;.')"/>
    </xsl:if>
    <xsl:if test="$public-id != '' and empty($from-public-id)">
      <xsl:sequence select="j2a:fail('unsupported-dtd',
          'Unsupported DOCTYPE public identifier &quot;' || $public-id || '&quot;. Supported inputs are the JATS Journal Publishing DTD v1.1, v1.2 and v1.3 (base, MathML3, OASIS Tables and OASIS Tables with MathML3 variants).')"/>
    </xsl:if>
    <xsl:if test="$public-id = '' and $system-id != '' and empty($from-system-id)">
      <xsl:message>[jats-archiving] DOCTYPE system identifier "<xsl:value-of select="$system-id"/>" is not a recognised JATS DTD; using dtd-version and content to choose the Archiving DTD.</xsl:message>
    </xsl:if>
    <xsl:if test="empty($version)">
      <xsl:sequence select="j2a:fail('unknown-version',
          'Cannot determine the JATS version: the input has no recognised DOCTYPE and no article/@dtd-version. Pass dtd_version=1.1, 1.2 or 1.3.')"/>
    </xsl:if>
    <xsl:if test="not($version = map:keys($release-dates))">
      <xsl:sequence select="j2a:fail('unsupported-version',
          'Unsupported JATS version &quot;' || $version || '&quot;. Supported versions are 1.1, 1.2 and 1.3.')"/>
    </xsl:if>
    <xsl:if test="not($variant = map:keys($variant-labels))">
      <xsl:sequence select="j2a:fail('unsupported-variant',
          'Unsupported dtd_variant &quot;' || $variant || '&quot;. Use base, mathml3, oasis or oasis-mathml3.')"/>
    </xsl:if>
    <xsl:if test="exists($attribute-version) and exists($detected-version) and $attribute-version != $detected-version">
      <xsl:message>[jats-archiving] article/@dtd-version="<xsl:value-of select="$attribute-version"/>" disagrees with the DOCTYPE (v<xsl:value-of select="$detected-version"/>); the DOCTYPE version is used.</xsl:message>
    </xsl:if>
    <xsl:if test="normalize-space($dtd_version) != '' and exists($detected-version) and normalize-space($dtd_version) != $detected-version">
      <xsl:message>[jats-archiving] dtd_version=<xsl:value-of select="$dtd_version"/> overrides the DOCTYPE version v<xsl:value-of select="$detected-version"/>.</xsl:message>
    </xsl:if>
    <xsl:if test="$detected?tag-set = $ARCHIVING">
      <xsl:message>[jats-archiving] The input already uses the Journal Archiving and Interchange DTD; content is copied unchanged.</xsl:message>
    </xsl:if>
  </xsl:template>

  <!-- ===================================================================== -->
  <!-- Content-model differences                                              -->
  <!-- ===================================================================== -->

  <!--
    Publishing:  ack = (object-id*, label?, title?, abstract*, kwd-group*, subj-group*, p*, sec*, ref-list*)   [1.3]
    Archiving:   ack = (sec-meta?, label?, title?, (para-level)*, sec*, (notes|fn-group|glossary|ref-list)*)
                 sec-meta = (object-id*, contrib-group*, abstract*, kwd-group*, subj-group*, permissions?)  [1.3]
    The Publishing-only children move into a leading sec-meta, keeping their relative order.
    ack has element-only content in both tag sets, so the indentation whitespace in front of a
    moved element is insignificant; it is dropped so no empty lines are left behind.
  -->
  <xsl:template match="ack[not(sec-meta)][object-id | abstract | kwd-group | subj-group]">
    <xsl:variable name="moved" select="object-id | abstract | kwd-group | subj-group"/>
    <xsl:variable name="moved-indentation"
                  select="text()[not(normalize-space())][following-sibling::node()[1] intersect $moved]"/>
    <xsl:copy>
      <xsl:apply-templates select="@*"/>
      <sec-meta>
        <xsl:apply-templates select="object-id, abstract, kwd-group, subj-group"/>
      </sec-meta>
      <xsl:apply-templates select="node() except ($moved | $moved-indentation)"/>
    </xsl:copy>
  </xsl:template>

</xsl:stylesheet>
