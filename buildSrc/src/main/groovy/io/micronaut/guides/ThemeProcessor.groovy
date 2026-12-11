package io.micronaut.guides

import io.micronaut.guides.core.DefaultGuideParser
import io.micronaut.guides.core.DefaultJsonSchemaProvider
import io.micronaut.guides.core.Guide
import io.micronaut.guides.core.GuideParser
import io.micronaut.guides.core.GuidesOption
import io.micronaut.guides.core.JsonSchemaProvider
import io.micronaut.json.JsonMapper

import java.util.regex.Pattern

class ThemeProcessor {

    private static final Pattern TOC_REGEX = ~/(?s)<div id="toc" class="toc2">\s*<div id="toctitle">Table of Contents<\/div>(.*)<\/div>\s*<\/div>\s*<div id="content">/
    private static final Pattern CONTENT_REGEX = ~/(?s)<div class="sectionbody">(.*)<\/div>\s*<\/div>\s*<\/div>\s*<\/body>/
    private static final String HTML_SECT1 = "<div class=\"sect1\">"
    private static final String HTML_DIV_COL_MD_8 = "</div></div><div class=\"row\"><div class=\"col-md-12\">"

    static void applyThemes(File template, File asciidoc, File dist,
                            File guidesFolder, String metadataConfigName) {

        String templateText = template.text

        //TODO. We should have an application context and get it from it.
        JsonMapper jsonMapper = JsonMapper.createDefault();
        JsonSchemaProvider jsonSchemaProvider = new DefaultJsonSchemaProvider();
        GuideParser guideParser = new DefaultGuideParser(jsonSchemaProvider, jsonMapper);
        List<Guide> metadatas = guideParser.parseGuidesMetadata(guidesFolder, metadataConfigName)
        for (Guide metadata : metadatas) {
            if (!Utils.process(metadata, false)) {
                continue
            }

            List<GuidesOption> guidesOptionList = GuideProjectGenerator.guidesOptions(metadata)
            for (GuidesOption guidesOption : guidesOptionList) {

                String text = templateText
                String folder = GuideProjectGenerator.folderName(metadata.slug, guidesOption)
                try {
                    File source = new File(asciidoc.path, folder + ".html")
                    File output = new File(dist.path, folder + ".html")
                    String html = source.text

                    String toc = html.find(TOC_REGEX){match, table -> table } ?: ''

                    String content =  html.find(CONTENT_REGEX){match, content -> content } ?: ''
                    if (content == '') {
                        throw new IllegalStateException("Could not extract guide content from ${source.path}")
                    }

                    content = content == '' ? '' : '''\
<div class="sect1">
<div class="sectionbody">
''' + content

                    String breadcrumb = '<a href="' + metadata.slug + '.html">' + metadata.title + '</a>' +
                            ' » <span class="breadcrumb_last" aria-current="page">' + guidesOption.buildTool + ' | ' + guidesOption.language + '</span>'

                    text = text.replace("@title@", metadata.title)
                    text = text.replace("@twittercard@", IndexGenerator.twitterCardHtml(dist, metadata))
                    text = text.replace("@breadcrumb@", breadcrumb)
                    text = text.replace("@toctitle@", 'Table of Contents')
                    text = text.replace("@bodyclass@", 'guide')
                    text = text.replace("@toccontent@", toc)
                    text = text.replace("@content@", content)
                    text = GuideAsciidocGenerator.postProcessText(text, guidesOption)

                    int index = fourthIndex(text)
                    if (index != -1) {
                        String start = text.substring(0, index)
                        String end = text.substring(index, text.length())
                        text = start + HTML_DIV_COL_MD_8 + end
                    }

                    output.text = text

                } catch (FileNotFoundException ignored) {
                }
            }
        }
    }

    private static int fourthIndex(String html) {
        int first = html.indexOf(HTML_SECT1)
        if (first != -1) {
            int second = html.indexOf(HTML_SECT1, first + 1)
            if (second != -1) {
                int third = html.indexOf(HTML_SECT1, second + 1)
                if (third != -1) {
                    return html.indexOf(HTML_SECT1, third + 1)
                }
            }
        }
        return -1
    }
}
