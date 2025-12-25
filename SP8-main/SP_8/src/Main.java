import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Введите путь к директории: ");
        String directoryPath = scanner.nextLine();
        try {
            processJavaFiles(directoryPath);
            System.out.println("Обфускация завершена успешно!");
        } catch (IOException e) {
            System.err.println("Ошибка: " + e.getMessage());
        } finally {
            scanner.close();
        }
    }
    private static void processJavaFiles(String directoryPath) throws IOException {
        Path dir = Paths.get(directoryPath);
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.java")) {
            for (Path file : stream) {
                System.out.println("Обработка файла: " + file.getFileName());
                obfuscateJavaFile(file);
            }
        }
    }
    private static void obfuscateJavaFile(Path file) throws IOException {
        // Читаю исходный код
        String content = Files.readString(file);
        // Удаляю комментарии
        content = removeComments(content);
        // Извлекаю идентификаторы
        Set<String> identifiers = extractIdentifiers(content);
        // Генерирую новые имена для идентификаторов
        Map<String, String> replacementMap = generateReplacements(identifiers);
        // Заменяю имена класса, конструкторов и файла
        String className = extractClassName(content);
        if (className != null) {
            String newClassName = generateShortName(replacementMap.size());
            replacementMap.put(className, newClassName);
            // Обновляю имя файла
            renameJavaFile(file, className, newClassName);
        }
        // Заменяю все идентификаторы
        content = replaceIdentifiers(content, replacementMap);
        // Удаляю лишние пробелы и переводы строк
        content = compressWhitespace(content);
        // Сохраняю обфусцированный код
        Files.write(file, content.getBytes());
    }
    private static String removeComments(String content) {
        // Удаляю многострочные комментарии /* */
        content = content.replaceAll("/\\*.*?\\*/", "");
        // Удаляю однострочные комментарии //
        content = content.replaceAll("//.*", "");
        return content;
    }
    private static Set<String> extractIdentifiers(String content) {
        Set<String> identifiers = new HashSet<>();
        // Регулярное выражение для поиска идентификаторов (переменных, методов)
        Pattern pattern = Pattern.compile("\\b([a-zA-Z_$][a-zA-Z0-9_$]*)\\b");
        Matcher matcher = pattern.matcher(content);
        // Ключевые слова Java, которые не нужно заменять
        Set<String> keywords = Set.of(
                "abstract", "assert", "boolean", "break", "byte", "case", "catch",
                "char", "class", "const", "continue", "default", "do", "double",
                "else", "enum", "extends", "final", "finally", "float", "for",
                "goto", "if", "implements", "import", "instanceof", "int", "interface",
                "long", "native", "new", "package", "private", "protected", "public",
                "return", "short", "static", "strictfp", "super", "switch",
                "synchronized", "this", "throw", "throws", "transient", "try",
                "void", "volatile", "while", "true", "false", "null"
        );
        while (matcher.find()) {
            String identifier = matcher.group(1);
            if (!keywords.contains(identifier) &&
                    !identifier.matches("^[A-Z][A-Z0-9_]*$") && // константы в UPPER_CASE
                    identifier.length() > 1) { // не заменяются однобуквенные имена
                identifiers.add(identifier);
            }
        }
        return identifiers;
    }
    private static Map<String, String> generateReplacements(Set<String> identifiers) {
        Map<String, String> replacementMap = new HashMap<>();
        List<String> identifiersList = new ArrayList<>(identifiers);
        // Сортирую по длине (сначала длинные имена)
        identifiersList.sort((a, b) -> Integer.compare(b.length(), a.length()));
        // Генерирую короткие имена
        char[] chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();
        int index = 0;
        for (String identifier : identifiersList) {
            String newName;
            if (identifiers.size() <= 52) {
                // Односимвольные имена
                newName = String.valueOf(chars[index % chars.length]);
            } else {
                // Двухсимвольные имена
                int firstChar = index / chars.length;
                int secondChar = index % chars.length;
                newName = String.valueOf(chars[firstChar % chars.length]) +
                        String.valueOf(chars[secondChar % chars.length]);
            }
            replacementMap.put(identifier, newName);
            index++;
        }
        return replacementMap;
    }
    private static String extractClassName(String content) {
        Pattern pattern = Pattern.compile("\\bclass\\s+([a-zA-Z_$][a-zA-Z0-9_$]*)\\b");
        Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
    private static void renameJavaFile(Path file, String oldClassName, String newClassName) throws IOException {
        String oldFileName = file.getFileName().toString();
        String newFileName = oldFileName.replace(oldClassName, newClassName);
        if (!oldFileName.equals(newFileName)) {
            Path newFile = file.resolveSibling(newFileName);
            Files.move(file, newFile, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("Файл переименован: " + oldFileName + " -> " + newFileName);
        }
    }
    private static String replaceIdentifiers(String content, Map<String, String> replacementMap) {
        for (Map.Entry<String, String> entry : replacementMap.entrySet()) {
            String oldName = entry.getKey();
            String newName = entry.getValue();
            // Заменяю только целые слова
            content = content.replaceAll("\\b" + Pattern.quote(oldName) + "\\b", newName);
        }
        return content;
    }
    private static String compressWhitespace(String content) {
        // Удаляю лишние пробелы
        content = content.replaceAll("\\s+", " ");
        // Удаляю пробелы вокруг операторов
        content = content.replaceAll("\\s*([=+\\-*/%&|^<>!]=?)\\s*", "$1");
        // Удаляю пробелы вокруг точек и запятых
        content = content.replaceAll("\\s*([.,;])\\s*", "$1");
        // Удаляю пробелы вокруг скобок
        content = content.replaceAll("\\s*([(){}\\[\\]])\\s*", "$1");
        // Удаляю лишние переводы строк, но оставляю структуру
        content = content.replaceAll("\\n\\s*\\n", "\n");
        return content.trim();
    }
    private static String generateShortName(int index) {
        char[] chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();
        if (index < 52) {
            return String.valueOf(chars[index]);
        } else {
            int firstChar = index / 52;
            int secondChar = index % 52;
            return String.valueOf(chars[firstChar]) + String.valueOf(chars[secondChar]);
        }
    }
}