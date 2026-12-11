package io.micronaut.guides

import com.fizzed.rocker.Rocker
import groovy.transform.CompileStatic
import groovy.transform.Memoized
import io.micronaut.context.ApplicationContext
import io.micronaut.core.annotation.NonNull
import io.micronaut.core.util.StringUtils
import io.micronaut.guides.GuideProjectGenerator
import io.micronaut.guides.core.*
import io.micronaut.starter.api.TestFramework
import io.micronaut.starter.build.dependencies.Coordinate
import io.micronaut.starter.build.dependencies.PomDependencyVersionResolver
import io.micronaut.starter.options.JdkVersion
import io.micronaut.starter.options.Language
import io.micronaut.starter.util.VersionInfo
import org.gradle.api.GradleException

import java.nio.file.Paths
import java.util.Locale
import java.util.Map.Entry
import java.util.regex.Matcher
import java.util.regex.Pattern
import java.util.stream.Collectors

import static io.micronaut.starter.api.TestFramework.SPOCK
import static io.micronaut.starter.application.ApplicationType.*
import static io.micronaut.starter.options.BuildTool.PYRONAUT
import static io.micronaut.starter.options.Language.PYTHON

@CompileStatic
class GuideAsciidocGenerator {

    private static final String INCLUDE_COMMONDIR = 'common:'
    private static final String CALLOUT = 'callout:'
    private static final String EXTERNAL = 'external:'
    private static final String EXTERNAL_PARAMETRIZED = 'external-template:'
    private static final String COMMON_PARAMETRIZED = 'common-template:'
    private static final Pattern GUIDE_LINK_REGEX = ~/(.*)guideLink:(.*)\[(.*)](.*)/
    private static final String CLI_MESSAGING = 'create-messaging-app'
    private static final String CLI_DEFAULT = 'create-app'
    private static final String CLI_GRPC = 'create-grpc-app'
    private static final String CLI_FUNCTION = 'create-function-app'
    private static final String CLI_CLI = 'create-cli-app'

    public static final int DEFAULT_MIN_JDK = 21
    public static final String EXCLUDE_FOR_LANGUAGES = ':exclude-for-languages:'
    public static final String ONLY_FOR_LANGUAGES = ':only-for-languages:'
    public static final String EXCLUDE_FOR_JDK_LOWER_THAN = ':exclude-for-jdk-lower-than:'
    public static final String EXCLUDE_FOR_BUILD = ':exclude-for-build:'
    public static final String DEFAULT_APP_NAME = "default"
    private static final String COMMON_LICENSE = "common:license.adoc[]"
    private static final Map<String, String> PYTHON_TEXT_REPLACEMENTS = [
            'Micronaut application': 'Pyronaut application'
    ]
    private static final Pattern PYTHON_METADATA_LINES = ~/(?m)^(Authors:|Micronaut Version:).*\R?/
    private static final Pattern PYTHON_EMPTY_FEATURES_ARGUMENT = ~/(?m)[ \t]+--features=([ \t]*\\)?(?=\r?\n|$)/

    static void generate(Guide metadata, File inputDir,
                         File asciidocDir, File projectDir) {
        generate(metadata, inputDir, asciidocDir, projectDir, null)
    }

    static void generate(Guide metadata, File inputDir,
                         File asciidocDir, File projectDir, Language languageFilter) {

        JdkVersion javaVersion = Utils.parseJdkVersion()
        if (metadata.maximumJavaVersion() != null && javaVersion.majorVersion() > metadata.maximumJavaVersion()) {
            println "not generating asciidoc for ${metadata.slug()}, JDK ${javaVersion.majorVersion()} > ${metadata.maximumJavaVersion()} "
            return
        }

        File asciidocFile = new File(inputDir, metadata.asciidoctor())
        assert asciidocFile.exists()
        List<String> allLines = asciidocFile.readLines()
        allLines.add("")
        allLines.add(COMMON_LICENSE)

        List<String> rawLinesExpanded = expandMacros(allLines, projectDir)
        List<File> guideDirs = [inputDir]
        if (metadata.base()) {
            guideDirs << new File(inputDir.parentFile, metadata.base())
        }

        List<GuidesOption> guidesOptionList = GuideProjectGenerator.guidesOptions(metadata)
                .findAll { GuidesOption option -> languageFilter == null || option.language == languageFilter }
        for (GuidesOption guidesOption : guidesOptionList) {
            String projectName = "${metadata.slug()}-${guidesOption.buildTool}-${guidesOption.language}"

            List<String> lines = []
            boolean excludeLineForLanguage = false
            boolean excludeLineForMinJdk = false
            boolean excludeLineForBuild = false
            boolean groupDependencies = false
            List<String> groupedDependencies = []
            for (String line : rawLinesExpanded) {

                if (line == EXCLUDE_FOR_BUILD) {
                    excludeLineForBuild = false
                } else if (line == EXCLUDE_FOR_LANGUAGES) {
                    excludeLineForLanguage = false
                } else if (line == ONLY_FOR_LANGUAGES) {
                    excludeLineForLanguage = false
                    continue
                } else if (line == EXCLUDE_FOR_JDK_LOWER_THAN) {
                    excludeLineForMinJdk = false
                }
                if (excludeLineForLanguage || excludeLineForBuild || excludeLineForMinJdk) {
                    continue
                }

                if (shouldProcessLine(line, 'source:')) {
                    lines.addAll(sourceIncludeLines(metadata.slug(), line, guidesOption, guideDirs))

                } else if (shouldProcessLine(line, 'test:')) {
                    lines.addAll(testIncludeLines(metadata.slug(), line, guidesOption, guideDirs))

                } else if (shouldProcessLine(line, 'rawTest:')) {
                    lines.addAll(rawTestIncludeLines(metadata.slug(), line, guidesOption.testFramework))

                } else if (shouldProcessLine(line, 'resource:')) {
                    lines.addAll(resourceIncludeLines(metadata.slug(), line, guidesOption))

                } else if (shouldProcessLine(line, 'testResource:')) {
                    lines.addAll(testResourceIncludeLines(metadata.slug(), line, guidesOption))

                } else if (shouldProcessLine(line, 'zipInclude:')) {
                    lines.addAll(zipIncludeLines(metadata.slug(), line))

                } else if (line == ':dependencies:') {
                    groupDependencies = !groupDependencies
                    if (!groupDependencies) {
                        // closing tag. Group and output them all together
                        lines.addAll(DependencyLines.asciidoc(groupedDependencies, guidesOption.buildTool, guidesOption.language))
                        groupedDependencies = []
                    }

                } else if (shouldProcessLine(line, 'dependency:')) {
                    if (groupDependencies) {
                        groupedDependencies << line
                    } else {
                        lines.addAll(DependencyLines.asciidoc(line, guidesOption.buildTool, guidesOption.language))
                    }

                } else if (line.startsWith(EXCLUDE_FOR_BUILD)) {
                    String[] builds = line.substring(EXCLUDE_FOR_BUILD.length()).split(',')
                    if (builds.any { it == guidesOption.buildTool.toString() }) {
                        excludeLineForBuild = true
                    }
                } else if (line.startsWith(EXCLUDE_FOR_LANGUAGES)) {
                    String[] languages = line.substring(EXCLUDE_FOR_LANGUAGES.length()).split(',')
                    if (languages.any { it == guidesOption.language.toString() }) {
                        excludeLineForLanguage = true
                    }
                } else if (line.startsWith(ONLY_FOR_LANGUAGES)) {
                    String[] languages = line.substring(ONLY_FOR_LANGUAGES.length()).split(',')
                    if (!languages.any { it == guidesOption.language.toString() }) {
                        excludeLineForLanguage = true
                    }
                } else if (line.startsWith(EXCLUDE_FOR_JDK_LOWER_THAN)) {
                    try {
                        String str = line.substring(EXCLUDE_FOR_JDK_LOWER_THAN.length())
                        if (StringUtils.isNotEmpty(str)) {
                            Integer minJdk = Integer.valueOf(str)
                            if ((metadata.minimumJavaVersion() ?: DEFAULT_MIN_JDK) >= minJdk) {
                                excludeLineForMinJdk = true
                            }
                        }
                    } catch (NumberFormatException ignored) {
                    }
                } else if (shouldProcessLine(line, 'rocker:')) {
                    lines.addAll(includeRocker(line))
                } else if (shouldProcessLine(line, 'diffLink:')) {
                    lines << buildDiffLink(line, guidesOption, metadata)
                } else {
                    lines << line
                }
            }

            String version = new File(projectDir, 'buildSrc/src/main/resources/version.txt').text.trim()

            String text = lines.join('\n')
            text = text.replace("{githubSlug}", metadata.slug())
            text = text.replace("@language@", StringUtils.capitalize(guidesOption.language.toString()))
            text = text.replace("@guideTitle@", metadata.title())
            text = text.replace("@guideIntro@", metadata.intro())
            text = text.replace("@micronaut@", version)
            text = text.replace("@lang@", guidesOption.language.toString())
            text = text.replace("@build@", guidesOption.buildTool.toString())
            text = text.replace("@testFramework@", guidesOption.testFramework.toString())
            text = text.replace("@authors@", metadata.authors().join(', '))
            text = text.replace("@languageextension@", guidesOption.language.extension)
            text = text.replace("@testsuffix@", guidesOption.testFramework == SPOCK ? 'Spec' : 'Test')
            text = text.replace("@sourceDir@", projectName)
            text = text.replace("@minJdk@", metadata.minimumJavaVersion()?.toString() ?: "21")
            text = text.replace("@api@", 'https://docs.micronaut.io/latest/api')
            String configurationFile = guidesOption.language == PYTHON ? 'config/application.toml' : 'application.properties'
            text = text.replace("@configuration-file@", configurationFile)
            String devConfigurationFile = guidesOption.language == PYTHON ? 'config/application-dev.toml' : 'src/main/resources/application-dev.properties'
            text = text.replace("@dev-configuration-file@", devConfigurationFile)

            text = text.replaceAll(~/@([\w-]*):?cli-command@/) { List<String> matches ->
                String app = matches[1] ?: 'default'
                String cliCommand = cliCommandForApp(metadata, app)
                        .orElseThrow {
                            new GradleException("No CLI command found for app: $app -- should be one of ${String.join(", ", metadata.apps().stream().map(App::name).map(n -> "@${n}:cli-command@").toList())}")
                        }
                guidesOption.language == PYTHON && cliCommand == CLI_DEFAULT ? 'create' : cliCommand
            }

            text = text.replaceAll(~/@([\w-]*):?features@/) { List<String> matches ->
                String app = matches[1] ?: 'default'
                featuresForApp(metadata, guidesOption, app).join(',')
            }

            text = text.replaceAll(~/@([\w-]*):?features-words@/) { List<String> matches ->
                String app = matches[1] ?: 'default'
                featuresWordsForApp(metadata, guidesOption, app)
            }

            for (Entry<String, Coordinate> entry : getCoordinates().entrySet()) {
                if (entry.value.version) {
                    text = text.replace("@${entry.key}Version@", entry.value.version)
                }
            }
            text = text.replace("@micronautVersion@", VersionInfo.getMicronautVersion())
            text = postProcessText(text, guidesOption)

            File renderedAsciidocFile = new File(asciidocDir, projectName + '.adoc')
            renderedAsciidocFile.createNewFile()
            renderedAsciidocFile.setText(text, 'UTF-8')
        }
    }

    static String postProcessText(String text, GuidesOption guidesOption) {
        postProcessText(text, guidesOption.language)
    }

    static String postProcessText(String text, Language language) {
        if (language == PYTHON) {
            text = text.replaceAll(PYTHON_METADATA_LINES, '')
            text = text.replaceAll(PYTHON_EMPTY_FEATURES_ARGUMENT, '')
            for (Entry<String, String> replacement : PYTHON_TEXT_REPLACEMENTS.entrySet()) {
                text = text.replace(replacement.key, replacement.value)
            }
        }
        text
    }

    private static Optional<String> cliCommandForApp(Guide metadata,
                                                     String appName) {
        App app = metadata.apps().find { it.name() == appName }
        if (app) {
            return Optional.of(cliCommandForApp(app))
        }
        Optional.empty()
    }

    private static String cliCommandForApp(App app) {
        switch (app.applicationType()) {
            case CLI:
                return CLI_CLI
            case FUNCTION:
                return CLI_FUNCTION
            case GRPC:
                return CLI_GRPC
            case MESSAGING:
                return CLI_MESSAGING
            case DEFAULT:
                return CLI_DEFAULT
        }
    }

    private static String featuresWordsForApp(Guide metadata,
                                              GuidesOption guidesOption,
                                              String app) {
        List<String> features = featuresForApp(metadata, guidesOption, app)
                .collect { '`' + it + '`' }
        if (features.size() > 1) {
            return "${features[0..-2].join(', ')}, and ${features[-1]}"
        }
        features[0]
    }

    private static List<String> featuresForApp(Guide metadata,
                                               GuidesOption guidesOption,
                                               String app) {
        App appEl = metadata.apps().find { it.name() == app }
        List<String> features = appEl ? GuideUtils.getAppVisibleFeatures(appEl, guidesOption.language) : []
        features
    }

    private static List<String> expandMacros(List<String> lines, File projectDir) {
        List<String> rawLines = []
        for (String rawLine : lines) {

            if (findInlineMacro(rawLine, 'guideLink:')) {
                rawLine = processGuideLink(rawLine)
            }

            if (rawLine.startsWith(CALLOUT) && rawLine.endsWith(']')) {
                rawLines << callout(rawLine, projectDir)
            } else if (rawLine.startsWith(INCLUDE_COMMONDIR) && rawLine.endsWith('[]')) {
                include rawLine, rawLines, projectDir, true
            } else if (rawLine.startsWith(EXTERNAL) && rawLine.endsWith(']')) {
                include rawLine, rawLines, projectDir, false
            } else if (rawLine.startsWith(COMMON_PARAMETRIZED) && rawLine.endsWith(']')) {
                rawLines.addAll includeParametrized(rawLine, projectDir, true)
            } else if (rawLine.startsWith(EXTERNAL_PARAMETRIZED) && rawLine.endsWith(']')) {
                rawLines.addAll includeParametrized(rawLine, projectDir, false)
            } else {
                rawLines << rawLine
            }
        }
        return rawLines
    }

    private static String callout(String rawLine, File projectDir) {
        String relativePath = parseFileName(rawLine, CALLOUT)
                .orElseThrow(() -> new GradleException("could not parse filename from callout for line: " + rawLine))
        relativePath = 'src/docs/common/callouts/callout-' + relativePath

        File file = new File(projectDir, relativePath)

        List<String> newLines = commonLines(file, projectDir)

        String line = newLines.first()

        for (int i = 0; i < 10; i++) {
            String value = extractFromParametersLine(rawLine, "arg" + i)
            if (value) {
                line = line.replace("{" + i + "}", value)
            }
        }

        line
    }

    private static List<String> includeParametrized(String rawLine, File projectDir, boolean snippet) {

        String prefix = snippet ? COMMON_PARAMETRIZED : EXTERNAL_PARAMETRIZED

        String relativePath = parseFileName(rawLine, prefix)
                .orElseThrow(() -> new GradleException("could not parse filename from include line: " + rawLine))

        if (snippet) {
            relativePath = 'src/docs/common/snippets/common-' + relativePath
        } else {
            relativePath = 'guides/' + relativePath
        }

        File file = new File(projectDir, relativePath)

        List<String> newLines = commonLines(file, projectDir)

        String pattern = "(\\{(\\d+)(_?([UL])?)})"

        // Create a Pattern object
        Pattern r = Pattern.compile(pattern)

        for (int i = 0; i < newLines.size(); i++) {
            String line = newLines[i]
            Matcher m = r.matcher(line)
            while (m.find()) {
                def replaceString = m.group(1)
                def argNum = m.group(2)
                String value = extractFromParametersLine(rawLine, "arg" + argNum)
                def letter = m.group(4)
                if (value) {
                    switch (letter) {
                        case 'U':
                            line = line.replace(replaceString, value.toUpperCase())
                            break
                        case 'L':
                            line = line.replace(replaceString, value.toUpperCase())
                            break
                        default:
                            line = line.replace(replaceString, value)
                            break
                    }
                    newLines[i] = line
                }
            }
        }

        newLines
    }

    private static void include(String rawLine, List<String> rawLines, File projectDir,
                                boolean snippet) {

        String prefix = snippet ? INCLUDE_COMMONDIR : EXTERNAL

        String relativePath = parseFileName(rawLine, prefix)
                .orElseThrow(() -> new GradleException("could not parse filename from include line: " + rawLine))

        if (snippet) {
            relativePath = 'src/docs/common/snippets/common-' + relativePath
        } else {
            relativePath = 'guides/' + relativePath
        }

        File file = new File(projectDir, relativePath)

        rawLines << '// Start: ' + relativePath
        rawLines.addAll commonLines(file, projectDir)
        rawLines << '// End: ' + relativePath
    }

    private static Optional<String> parseFileName(String line, String prefix, String suffix = '.adoc') {
        if (line.contains(prefix) && line.contains('[')) {
            String name = line.substring(line.indexOf(prefix) + prefix.length(), line.indexOf('['))
            if (!name.endsWith(suffix)) {
                name += suffix
            }
            return Optional.of(name)
        }
        Optional.empty()
    }

    private static Optional<Integer> parseNumber(String rawLine) {
        if (rawLine.startsWith(CALLOUT) && rawLine.endsWith(']')) {
            String number = extractFromParametersLine(rawLine, 'number')
            try {
                if (number) {
                    return Optional.of(Integer.valueOf(number))
                }
                return Optional.of(Integer.valueOf(rawLine.substring(rawLine.indexOf('[') + '['.length(), rawLine.indexOf(']'))))
            } catch (NumberFormatException ignored) {
            }
        }
        Optional.empty()
    }

    private static List<String> commonLines(File file, File projectDir) {
        assert file.exists()
        return expandMacros(file.readLines(), projectDir)
    }

    private static boolean shouldProcessLine(String line, String macro) {
        line.startsWith(macro) && line.contains('[') && line.endsWith(']')
    }

    private static boolean findInlineMacro(String line, String macro) {
        if (line.contains(macro)) {
            int indexBracket = line.indexOf('[')
            indexBracket > -1 && line.indexOf(']') > indexBracket
        } else {
            false
        }
    }

    private static String extractName(String line, String macro) {
        line.substring(macro.length(), line.indexOf('['))
    }

    private static List<String> sourceIncludeLines(String slug, String line, GuidesOption guidesOption, List<File> guideDirs) {
        sourceIncludeLines(slug, line, guidesOption, false, 'source:', guideDirs)
    }

    private static List<String> testIncludeLines(String slug, String line, GuidesOption guidesOption, List<File> guideDirs) {
        sourceIncludeLines(slug, line, guidesOption, true, 'test:', guideDirs)
    }

    private static List<String> resourceIncludeLines(String slug, String line, GuidesOption guidesOption) {
        resourceIncludeLines(slug, line, 'main', 'resource:', guidesOption)
    }

    private static List<String> testResourceIncludeLines(String slug, String line, GuidesOption guidesOption) {
        resourceIncludeLines(slug, line, 'test', 'testResource:', guidesOption)
    }

    private static List<String> zipIncludeLines(String slug, String line) {
        String fileName = extractName(line, 'zipInclude:')
        List<String> tagNames = extractTags(line)

        List<String> tags = tagNames ? tagNames.collect { "tag=" + it } : []
        String asciidoctorLang = resolveAsciidoctorLanguage(fileName)

        List<String> lines = [
                '[source,' + asciidoctorLang + ']',
                '.' + fileName,
                '----']
        if (tags) {
            for (String tag : tags) {
                lines << "include::{sourceDir}/$slug/@sourceDir@/${fileName}[${tag}]\n".toString()
            }
        } else {
            lines << "include::{sourceDir}/$slug/@sourceDir@/${fileName}[]".toString()
        }
        lines << '----'
        lines
    }

    private static List<String> sourceIncludeLines(String slug, String line, GuidesOption guidesOption, boolean testSource, String macro, List<File> guideDirs) {
        String name = extractName(line, macro)
        String appName = extractAppName(line)
        if (appName == DEFAULT_APP_NAME) {
            appName == ""
        }
        List<String> tagNames = extractTags(line)
        List<String> tags = tagNames ? tagNames.collect { "tag=" + it } : []

        String indent = extractIndent(line)

        String sourcePath = testSource ? testPath(appName, name, guidesOption) : mainPath(appName, name, guidesOption)
        String normalizedSourcePath = (Paths.get(sourcePath)).normalize()
        List<String> lines = [
                '[source,@lang@]',
                '.' + normalizedSourcePath,
                '----',
        ]
        if (tags) {
            for (String tag : tags) {
                String attrs = tag
                if (StringUtils.isNotEmpty(indent)) {
                    attrs += ",${indent}"
                }
                lines << "include::{sourceDir}/$slug/@sourceDir@/${sourcePath}[${attrs}]\n".toString()
            }
        } else {
            List<String> attributes = new ArrayList<>()
            if (isPyronautPython(guidesOption)) {
                int firstLine = firstLineAfterPythonLicenseHeader(guideDirs, appName, sourcePath)
                if (firstLine > 1) {
                    attributes.add("lines=${firstLine}..-1".toString())
                }
            } else {
                attributes.add("lines=${numberOfLinesInLicenseHeader()}..-1".toString())
            }
            if (StringUtils.isNotEmpty(indent)) {
                attributes.add(indent)
            }
            lines << "include::{sourceDir}/$slug/@sourceDir@/${sourcePath}[${String.join(";", attributes)}]".toString()
        }

        lines << '----'
        lines
    }

    @NonNull
    static String mainPath(@NonNull String appName,
                           @NonNull String fileName) {
        pathByFolder(appName, fileName, 'main')
    }

    @NonNull
    static String mainPath(@NonNull String appName,
                           @NonNull String fileName,
                           @NonNull GuidesOption guidesOption) {
        pathByFolder(appName, fileName, 'main', guidesOption)
    }

    @NonNull
    static String testPath(@NonNull String appName,
                           @NonNull String name,
                           @NonNull TestFramework testFramework) {
        String fileName = name
        if (testFramework) {
            if (name.endsWith('Test')) {
                fileName = name.substring(0, name.indexOf('Test'))
                fileName += testFramework == SPOCK ? 'Spec' : 'Test'
            }
        }

        pathByFolder(appName, fileName, 'test')
    }

    @NonNull
    static String testPath(@NonNull String appName,
                           @NonNull String name,
                           @NonNull GuidesOption guidesOption) {
        String fileName = name
        if (guidesOption.testFramework) {
            if (name.endsWith('Test')) {
                fileName = name.substring(0, name.indexOf('Test'))
                fileName += guidesOption.testFramework == SPOCK ? 'Spec' : 'Test'
            }
        }

        pathByFolder(appName, fileName, 'test', guidesOption)
    }

    @NonNull
    private static String pathByFolder(@NonNull String appName,
                                       @NonNull String fileName,
                                       String folder) {
        String module = appName ? appName + '/' : ''
        "${module}src/${folder}/@lang@/example/micronaut/${fileName}.@languageextension@"
    }

    @NonNull
    private static String pathByFolder(@NonNull String appName,
                                       @NonNull String fileName,
                                       String folder,
                                       @NonNull GuidesOption guidesOption) {
        String module = appName ? appName + '/' : ''
        if (isPyronautPython(guidesOption)) {
            String sourceFolder = folder == 'test' ? 'tests' : 'src'
            String target = folder == 'test' ? pythonTestModuleName(fileName) : pythonModuleName(fileName)
            return "${module}${sourceFolder}/example/micronaut/${target}.${guidesOption.language.extension}"
        }
        "${module}src/${folder}/${guidesOption.language}/example/micronaut/${fileName}.${guidesOption.language.extension}"
    }

    private static List<String> rawTestIncludeLines(String slug, String line, TestFramework testFramework) {
        String fileName = extractName(line, 'rawTest:')
        String appName = extractAppName(line)
        List<String> tagNames = extractTags(line)

        String module = appName ? appName + '/' : ""
        List<String> tags = tagNames ? tagNames.collect { "tag=" + it } : []

        String fileExtension = testFramework.toTestFramework().defaultLanguage.getExtension()
        String langTestFolder = testFramework.toTestFramework().defaultLanguage.getTestSrcDir()

        List<String> lines = [
                "[source,${fileExtension}]".toString(),
                ".${module}${langTestFolder}/example/micronaut/${fileName}.${fileExtension}".toString(),
                '----',
        ]
        if (tags) {
            for (String tag : tags) {
                lines.add("include::{sourceDir}/$slug/@sourceDir@/${module}${langTestFolder}/example/micronaut/${fileName}.${fileExtension}[${tag}]\n".toString())
            }
        } else {
            lines.add("include::{sourceDir}/$slug/@sourceDir@/${module}${langTestFolder}/example/micronaut/${fileName}.${fileExtension}[]".toString())
        }

        lines.add('----')
        lines
    }

    private static List<String> resourceIncludeLines(String slug, String line, String resourceDir, String macro, GuidesOption guidesOption) {
        String fileName = extractName(line, macro)
        String appName = extractAppName(line)
        List<String> tagNames = extractTags(line)

        String module = appName ? appName + '/' : ""
        List<String> tags = tagNames ? tagNames.collect { "tag=" + it } : []
        String asciidoctorLang = resolveAsciidoctorLanguage(fileName)

        String resourceFolder = isPyronautPython(guidesOption)
                ? (resourceDir == 'test' ? 'tests-config' : 'config')
                : "src/${resourceDir}/resources"
        String pathcallout = fileName.startsWith('../') ? ".${module}${resourceFolder}/${fileName.substring('../'.length())}" :
                ".${module}${resourceFolder}/${fileName}"
        List<String> lines = [
                "[source,${asciidoctorLang}]".toString(),
                pathcallout,
                "----",
        ]
        if (tags) {
            for (String tag : tags) {
                lines.add("include::{sourceDir}/$slug/@sourceDir@/${module}${resourceFolder}/${fileName}[${tag}]\n".toString())
            }
        } else {
            lines.add("include::{sourceDir}/$slug/@sourceDir@/${module}${resourceFolder}/${fileName}[]".toString())
        }
        lines << '----'
        lines
    }

    /**
     * Python sources only sometimes carry a license header, so the header length is read from the guide's source file.
     *
     * @return The 1-based line where the code starts, or 1 if the file has no license header or cannot be found.
     */
    private static int firstLineAfterPythonLicenseHeader(List<File> guideDirs, String appName, String sourcePath) {
        String module = appName ? appName + '/' : ''
        String relativePath = sourcePath.substring(module.length())
        File source = guideDirs.collect { File guideDir -> new File(guideDir, "${module}python/${relativePath}") }
                .find { File file -> file.isFile() }
        if (source == null) {
            return 1
        }
        List<String> sourceLines = source.readLines()
        int header = 0
        while (header < sourceLines.size() && sourceLines[header].startsWith('#')) {
            header++
        }
        if (header == 0 || !sourceLines.subList(0, header).any { String sourceLine -> sourceLine.contains('Licensed under') }) {
            return 1
        }
        while (header < sourceLines.size() && sourceLines[header].isBlank()) {
            header++
        }
        header + 1
    }

    private static boolean isPyronautPython(GuidesOption guidesOption) {
        guidesOption.buildTool == PYRONAUT && guidesOption.language == PYTHON
    }

    private static String pythonModuleName(String target) {
        if (target.contains('_') || target == target.toLowerCase(Locale.ENGLISH)) {
            return target
        }
        target.replaceAll(/([a-z0-9])([A-Z])/, '$1_$2')
                .replaceAll(/([A-Z]+)([A-Z][a-z])/, '$1_$2')
                .toLowerCase(Locale.ENGLISH)
    }

    private static String pythonTestModuleName(String target) {
        String normalized = target.endsWith('Test') ? target.substring(0, target.length() - 'Test'.length()) : target
        normalized = pythonModuleName(normalized)
        normalized.startsWith('test_') ? normalized : "test_${normalized}"
    }

    private static List<String> includeRocker(String line) {
        String name = extractName(line, 'rocker:')
        String rendered = Rocker.template("io/micronaut/guides/feature/template/${name}.rocker.raw").render()
        return rendered.split("\\r?\\n|\\r") as List
    }

    @NonNull
    private static List<String> featureNames(@NonNull String line,
                                             @NonNull App app,
                                             @NonNull GuidesOption guidesOption) {
        String features = extractFromParametersLine(line, 'features')
        List<String> featureNames
        if (features) {
            featureNames = features.tokenize('|')
        } else {
            featureNames = ([] as List<String>) + GuideUtils.getAppVisibleFeatures(app, guidesOption.language)
        }

        String featureExcludes = extractFromParametersLine(line, 'featureExcludes')
        List<String> excludedFeatureNames
        if (featureExcludes) {
            excludedFeatureNames = featureExcludes.tokenize('|')
        } else {
            excludedFeatureNames = []
        }
        featureNames.removeAll excludedFeatureNames
        featureNames
    }

    private static String buildDiffLink(String line, GuidesOption guidesOption, Guide metadata) {
        String appName = extractAppName(line) ?: DEFAULT_APP_NAME
        App app = metadata.apps().find { it.name() == appName }
        return 'https://micronaut.io/launch?' +
                featureNames(line, app, guidesOption).collect { 'features=' + it }.join('&') +
                '&lang=' + guidesOption.language.name() +
                '&build=' + guidesOption.buildTool.name() +
                '&test=' + guidesOption.testFramework.name() +
                '&name=' + (appName == DEFAULT_APP_NAME ? 'micronautguide' : appName) +
                '&type=' + app.applicationType().name() +
                '&package=example.micronaut' +
                '&activity=diff' +
                '[Diff, window="_blank"]'
    }

    private static String processGuideLink(String line) {
        line.find(GUIDE_LINK_REGEX) { String match, String before, String slug, String text, String after ->
            "${before}link:${slug}.html[$text]$after"
        }
    }

    private static String extractAppName(String line) {
        extractFromParametersLine(line, 'app')
    }

    private static String extractIndent(String line) {
        String indentValue = extractFromParametersLine(line, 'indent')
        indentValue ? "indent=$indentValue" : ""
    }

    private static String extractTagName(String line) {
        extractFromParametersLine(line, 'tag')
    }

    private static List<String> extractTags(String line) {
        String attributeValue = extractFromParametersLine(line, 'tags')
        if (attributeValue) {
            return attributeValue.tokenize('|')
        }

        [extractTagName(line)].findAll { it }
    }

    private static String extractFromParametersLine(String line, String attributeName) {

        List<String> attrs = line.substring(line.indexOf("[") + 1, line.indexOf("]")).tokenize(",")

        return attrs
                .stream()
                .filter({ it.startsWith(attributeName) })
                .map({ it.tokenize("=") })
                .map({ it.get(1) })
                .findFirst()
                .orElse("")
    }

    private static String resolveAsciidoctorLanguage(String fileName) {
        String extension = fileName.indexOf(".") > 0 ?
                fileName.substring(fileName.lastIndexOf(".") + 1, fileName.length()) : ''

        switch (extension.toLowerCase()) {
            case 'yml':
            case 'yaml':
                return 'yaml'
            case 'html':
            case 'vm':
            case 'hbs':
                return 'html'
            case 'xml':
                return 'xml'
            default:
                return extension.toLowerCase()
        }
    }

    private static Map<String, Coordinate> getCoordinates() {
        try (ApplicationContext context = ApplicationContext.run()) {
            PomDependencyVersionResolver pomDependencyVersionResolver = context.getBean(PomDependencyVersionResolver)
            return pomDependencyVersionResolver.getCoordinates()
        }
    }

    @Memoized
    private static int numberOfLinesInLicenseHeader() {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader()
        URL resource = classLoader.getResource(GuideProjectGenerator.LICENSEHEADER)
        resource.readLines().size() + 1
    }
}
