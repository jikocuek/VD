package com.code2video.studio.engine

import com.code2video.studio.data.CodeLanguage

data class CodeToken(
    val text: String,
    val type: TokenType,
    val start: Int,
    val end: Int
)

enum class TokenType {
    KEYWORD, STRING, COMMENT, FUNCTION, NUMBER, OPERATOR, IDENTIFIER, WHITESPACE, PUNCTUATION, OTHER
}

data class CodeBlock(
    val startLine: Int,
    val endLine: Int,
    val type: BlockType,
    val content: String,
    val explanation: String = ""
)

enum class BlockType {
    IMPORT, FUNCTION, CLASS, LOOP, CONDITION, STATEMENT, COMMENT, HTML_TAG, CSS_RULE
}

class CodeAnalyzer {

    private val keywords = mapOf(
        CodeLanguage.JAVASCRIPT to setOf(
            "const", "let", "var", "function", "return", "if", "else", "for", "while", "class",
            "import", "export", "from", "async", "await", "try", "catch", "new", "this", "true", "false", "null", "undefined"
        ),
        CodeLanguage.TYPESCRIPT to setOf(
            "const", "let", "var", "function", "return", "if", "else", "for", "while", "class",
            "import", "export", "from", "async", "await", "try", "catch", "new", "this", "true", "false", "null",
            "interface", "type", "enum", "implements", "extends", "public", "private", "protected", "readonly"
        ),
        CodeLanguage.PYTHON to setOf(
            "def", "class", "return", "if", "elif", "else", "for", "while", "import", "from", "as",
            "try", "except", "finally", "with", "lambda", "True", "False", "None", "and", "or", "not", "in", "is"
        ),
        CodeLanguage.JAVA to setOf(
            "public", "private", "protected", "class", "interface", "extends", "implements", "return",
            "if", "else", "for", "while", "new", "this", "super", "static", "final", "void", "int", "String",
            "boolean", "true", "false", "null", "try", "catch", "throw", "throws", "import", "package"
        ),
        CodeLanguage.KOTLIN to setOf(
            "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when", "for", "while",
            "import", "package", "true", "false", "null", "this", "super", "override", "private", "public",
            "internal", "data", "sealed", "suspend", "companion", "object"
        ),
        CodeLanguage.CPP to setOf(
            "int", "float", "double", "char", "bool", "void", "class", "struct", "return", "if", "else",
            "for", "while", "new", "delete", "this", "public", "private", "protected", "virtual", "const",
            "static", "include", "namespace", "using", "true", "false", "nullptr"
        ),
        CodeLanguage.HTML to setOf(
            "html", "head", "body", "div", "span", "p", "a", "img", "script", "style", "link", "meta",
            "title", "h1", "h2", "h3", "ul", "li", "table", "tr", "td", "form", "input", "button"
        ),
        CodeLanguage.CSS to setOf(
            "color", "background", "margin", "padding", "border", "width", "height", "display", "flex",
            "grid", "position", "top", "left", "right", "bottom", "font-size", "font-weight", "text-align"
        ),
        CodeLanguage.JSON to emptySet(),
        CodeLanguage.XML to setOf("xml", "version", "encoding")
    )

    fun tokenize(code: String, language: CodeLanguage): List<CodeToken> {
        val tokens = mutableListOf<CodeToken>()
        var i = 0
        val len = code.length
        val langKeywords = keywords[language] ?: emptySet()

        while (i < len) {
            when {
                code[i].isWhitespace() -> {
                    val start = i
                    while (i < len && code[i].isWhitespace()) i++
                    tokens.add(CodeToken(code.substring(start, i), TokenType.WHITESPACE, start, i))
                }
                // Comments
                language in listOf(CodeLanguage.JAVASCRIPT, CodeLanguage.TYPESCRIPT, CodeLanguage.JAVA, CodeLanguage.KOTLIN, CodeLanguage.CPP) &&
                        i + 1 < len && code[i] == '/' && code[i + 1] == '/' -> {
                    val start = i
                    while (i < len && code[i] != '\n') i++
                    tokens.add(CodeToken(code.substring(start, i), TokenType.COMMENT, start, i))
                }
                language == CodeLanguage.PYTHON && code[i] == '#' -> {
                    val start = i
                    while (i < len && code[i] != '\n') i++
                    tokens.add(CodeToken(code.substring(start, i), TokenType.COMMENT, start, i))
                }
                // Strings
                code[i] == '"' || code[i] == '\'' || code[i] == '`' -> {
                    val quote = code[i]
                    val start = i
                    i++
                    while (i < len && code[i] != quote) {
                        if (code[i] == '\\' && i + 1 < len) i += 2 else i++
                    }
                    if (i < len) i++
                    tokens.add(CodeToken(code.substring(start, i), TokenType.STRING, start, i))
                }
                // Numbers
                code[i].isDigit() -> {
                    val start = i
                    while (i < len && (code[i].isDigit() || code[i] == '.' || code[i] == 'x' || code[i] in 'a'..'f' || code[i] in 'A'..'F')) i++
                    tokens.add(CodeToken(code.substring(start, i), TokenType.NUMBER, start, i))
                }
                // Identifiers / keywords
                code[i].isLetter() || code[i] == '_' || code[i] == '$' -> {
                    val start = i
                    while (i < len && (code[i].isLetterOrDigit() || code[i] == '_' || code[i] == '$')) i++
                    val text = code.substring(start, i)
                    val type = when {
                        text in langKeywords -> TokenType.KEYWORD
                        i < len && code[i] == '(' -> TokenType.FUNCTION
                        else -> TokenType.IDENTIFIER
                    }
                    tokens.add(CodeToken(text, type, start, i))
                }
                // Operators / punctuation
                else -> {
                    val start = i
                    i++
                    tokens.add(CodeToken(code.substring(start, i), TokenType.OPERATOR, start, i))
                }
            }
        }
        return tokens
    }

    fun identifyBlocks(code: String, language: CodeLanguage): List<CodeBlock> {
        val lines = code.lines()
        val blocks = mutableListOf<CodeBlock>()
        var i = 0

        while (i < lines.size) {
            val line = lines[i].trim()
            when {
                line.startsWith("import ") || line.startsWith("from ") || line.startsWith("#include") ||
                        line.startsWith("package ") -> {
                    val start = i
                    while (i < lines.size && (lines[i].trim().startsWith("import") || lines[i].trim().startsWith("from") ||
                                lines[i].trim().startsWith("#include") || lines[i].trim().startsWith("package"))) {
                        i++
                    }
                    blocks.add(CodeBlock(start, i - 1, BlockType.IMPORT, lines.subList(start, i).joinToString("\n"),
                        "Importing dependencies and modules"))
                }
                line.startsWith("def ") || line.startsWith("function ") || line.startsWith("fun ") ||
                        (line.contains("(") && line.contains(")") && (line.contains("{") || i + 1 < lines.size && lines[i + 1].trim().startsWith("{"))) -> {
                    val start = i
                    var braceCount = 0
                    var started = false
                    while (i < lines.size) {
                        val l = lines[i]
                        braceCount += l.count { it == '{' } - l.count { it == '}' }
                        if (l.contains("{") || l.contains(":")) started = true
                        i++
                        if (started && braceCount <= 0 && language != CodeLanguage.PYTHON) break
                        if (language == CodeLanguage.PYTHON && started && l.isNotBlank() && !l.startsWith(" ") && !l.startsWith("\t") && i > start + 1) {
                            i--
                            break
                        }
                    }
                    val content = lines.subList(start, i).joinToString("\n")
                    val name = extractFunctionName(line)
                    blocks.add(CodeBlock(start, i - 1, BlockType.FUNCTION, content,
                        "Defining function $name"))
                }
                line.startsWith("class ") || line.startsWith("interface ") || line.startsWith("object ") -> {
                    val start = i
                    var braceCount = 0
                    var started = false
                    while (i < lines.size) {
                        val l = lines[i]
                        braceCount += l.count { it == '{' } - l.count { it == '}' }
                        if (l.contains("{") || l.contains(":")) started = true
                        i++
                        if (started && braceCount <= 0) break
                    }
                    blocks.add(CodeBlock(start, i - 1, BlockType.CLASS, lines.subList(start, i).joinToString("\n"),
                        "Defining class or interface"))
                }
                line.startsWith("for ") || line.startsWith("while ") || line.startsWith("for(") || line.startsWith("while(") -> {
                    val start = i
                    var braceCount = 0
                    var started = false
                    while (i < lines.size) {
                        val l = lines[i]
                        braceCount += l.count { it == '{' } - l.count { it == '}' }
                        if (l.contains("{") || l.contains(":")) started = true
                        i++
                        if (started && braceCount <= 0) break
                    }
                    blocks.add(CodeBlock(start, i - 1, BlockType.LOOP, lines.subList(start, i).joinToString("\n"),
                        "Loop construct"))
                }
                line.startsWith("if ") || line.startsWith("if(") || line.startsWith("else") || line.startsWith("elif") || line.startsWith("when ") -> {
                    val start = i
                    var braceCount = 0
                    var started = false
                    while (i < lines.size) {
                        val l = lines[i]
                        braceCount += l.count { it == '{' } - l.count { it == '}' }
                        if (l.contains("{") || l.contains(":")) started = true
                        i++
                        if (started && braceCount <= 0) break
                    }
                    blocks.add(CodeBlock(start, i - 1, BlockType.CONDITION, lines.subList(start, i).joinToString("\n"),
                        "Conditional logic"))
                }
                line.startsWith("//") || line.startsWith("#") || line.startsWith("/*") -> {
                    blocks.add(CodeBlock(i, i, BlockType.COMMENT, line, "Comment"))
                    i++
                }
                else -> {
                    if (line.isNotBlank()) {
                        blocks.add(CodeBlock(i, i, BlockType.STATEMENT, line, "Statement execution"))
                    }
                    i++
                }
            }
        }
        return blocks
    }

    private fun extractFunctionName(line: String): String {
        val patterns = listOf(
            Regex("""(?:function|def|fun)\s+(\w+)"""),
            Regex("""(\w+)\s*=\s*(?:function|\()"""),
            Regex("""(\w+)\s*\(""")
        )
        for (p in patterns) {
            val m = p.find(line)
            if (m != null) return m.groupValues[1]
        }
        return "anonymous"
    }

    fun generateExplanations(blocks: List<CodeBlock>): List<String> {
        return blocks.map { it.explanation.ifEmpty { "Processing code block" } }
    }
}
