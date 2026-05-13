import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.*;

/**
 * ╔══════════════════════════════════════════╗
 * ║       JARVIS - AI Assistant (Java)       ║
 * ║       Powered by Ollama (Local AI)       ║
 * ╚══════════════════════════════════════════╝
 *
 * COMPILE:  javac Jarvis.java -d out
 * RUN:      java -cp out Jarvis
 *
 * REQUIREMENTS:
 *   1. Ollama chal raha ho        → ollama serve
 *   2. listen.py same folder mein ho
 *   3. vosk-model-small-hi-0.22   same folder mein ho
 *   4. pip install vosk sounddevice
 *
 * VOICE MODE: microphone se bolo, Jarvis sunega!
 * TYPE MODE : keyboard se type karo
 * Switch    : "voice mode" ya "type mode" bolo/likho
 */
public class Jarvis {

    // ─────────────────────────────────────────
    //  OLLAMA SETTINGS
    //  Apna installed model naam yahan daalo
    //  Common models: llama3, mistral, gemma2, phi3, llama3.2
    //  Check karo: ollama list
    // ─────────────────────────────────────────
    private static final String OLLAMA_MODEL = "llama3.2:latest"; // <-- APNA MODEL NAAM YAHAN DAALO
    private static final String OLLAMA_URL   = "http://localhost:11434/api/chat";
    // ─────────────────────────────────────────

    private static final String SYSTEM_PROMPT =
        "You are Jarvis, a smart and helpful AI assistant. " +
        "Keep responses SHORT (2-3 sentences max). " +
        "No bullet points, no markdown formatting. " +
        "Speak naturally. " +
        "Reply in the same language the user uses (Hindi or English).";

    // Chat history (last 10 messages)
    private static final List<String[]> chatHistory = new ArrayList<>();

    private static final Scanner scanner = new Scanner(System.in);

    // Voice mode: true = microphone, false = keyboard
    private static boolean voiceMode = false;

    // ─────────────────────────────────────────
    //  MAIN
    // ─────────────────────────────────────────
    public static void main(String[] args) {
        printBanner();
        speak("Hello! Main Jarvis hoon. Voice mode ke liye kaho voice mode on.");

        while (true) {
            String input = getInput();
            if (input == null || input.isBlank()) continue;
            process(input);
        }
    }

    // ─────────────────────────────────────────
    //  INPUT  (Voice ya Type — mode ke hisaab se)
    // ─────────────────────────────────────────
    private static String getInput() {
        if (voiceMode) {
            return listenVosk();
        } else {
            System.out.print("\n⌨️  Aap: ");
            try {
                String line = scanner.nextLine();
                return line == null ? null : line.trim();
            } catch (NoSuchElementException e) {
                return "exit";
            }
        }
    }

    // ─────────────────────────────────────────
    //  VOSK VOICE INPUT  (listen.py call karta hai)
    // ─────────────────────────────────────────
    private static String listenVosk() {
        try {
            System.out.println("\n🎤 Bol rahe hain... (chup hone par ruk jaayega)");

            ProcessBuilder pb = new ProcessBuilder("python", "listen.py");
            pb.redirectErrorStream(false);
            pb.directory(new File(System.getProperty("user.dir")));
            Process process = pb.start();

            // stdout se recognized text lo
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)
            );
            String text = reader.readLine();
            process.waitFor();

            if (text == null || text.isBlank()) {
                System.out.println("  (kuch samajh nahi aaya, dobara bolo)");
                return "";
            }

            System.out.println("🗣️  Aap: " + text);
            return text.trim();

        } catch (Exception e) {
            System.out.println("Voice input error: " + e.getMessage());
            return "";
        }
    }

    // ─────────────────────────────────────────
    //  PROCESS COMMAND
    // ─────────────────────────────────────────
    private static void process(String input) {
        String cmd = input.toLowerCase().trim();

        // ── Exit ──
        if (matches(cmd, "exit|quit|bye|goodbye|band kar|alvida")) {
            speak("Goodbye! Have a great day!");
            System.exit(0);
        }

        // ── Voice Mode ON ──
        if (matches(cmd, "voice mode|microphone on|awaaz mode|bolna hai")) {
            voiceMode = true;
            speak("Voice mode on ho gaya. Ab bolte raho!");
            return;
        }

        // ── Voice Mode OFF ──
        if (matches(cmd, "type mode|keyboard mode|likhna hai|voice band")) {
            voiceMode = false;
            speak("Type mode on ho gaya.");
            return;
        }

        // ── Help ──
        if (matches(cmd, "help|kya kar sakte|commands")) {
            printHelp();
            return;
        }

        // ── Time ──
        if (matches(cmd, ".*time.*|.*samay.*|.*kitne baje.*|.*baj.*")) {
            String t = new SimpleDateFormat("hh:mm a").format(new Date());
            speak("Abhi " + t + " baj rahe hain.");
            return;
        }

        // ── Date ──
        if (matches(cmd, ".*date.*|.*aaj.*|.*today.*")) {
            String d = new SimpleDateFormat("dd MMMM yyyy, EEEE").format(new Date());
            speak("Aaj " + d + " hai.");
            return;
        }

        // ── Open Chrome ──
        if (matches(cmd, ".*chrome.*|.*browser.*")) {
            openApp("chrome");
            return;
        }

        // ── Notepad ──
        if (matches(cmd, ".*notepad.*")) {
            openApp("notepad");
            return;
        }

        // ── Calculator ──
        if (matches(cmd, ".*calculator.*|.*calc.*")) {
            openApp("calc");
            return;
        }

        // ── YouTube ──
        if (matches(cmd, ".*youtube.*")) {
            String query = cmd.replaceAll("youtube pe|youtube|play|open|chala|search", "").trim();
            if (!query.isEmpty()) {
                openURL("https://www.youtube.com/results?search_query=" + encode(query));
                speak(query + " YouTube pe search kar raha hoon.");
            } else {
                openURL("https://www.youtube.com");
                speak("YouTube khol raha hoon.");
            }
            return;
        }

        // ── Google Search ──
        if (matches(cmd, ".*search.*|.*google.*|.*dhundo.*")) {
            String query = cmd.replaceAll("search karo|search|google karo|google|dhundo|pe", "").trim();
            if (!query.isEmpty()) {
                openURL("https://www.google.com/search?q=" + encode(query));
                speak(query + " Google pe search kar raha hoon.");
            } else {
                speak("Kya search karna hai?");
            }
            return;
        }

        // ── Shutdown ──
        if (matches(cmd, ".*shutdown.*|.*band karo computer.*")) {
            speak("System shutdown ho raha hai.");
            runCommand("shutdown /s /t 3");
            return;
        }

        // ── Restart ──
        if (matches(cmd, ".*restart.*")) {
            speak("System restart ho raha hai.");
            runCommand("shutdown /r /t 3");
            return;
        }

        // ── Clear screen ──
        if (matches(cmd, "clear|cls|saaf karo")) {
            clearScreen();
            return;
        }

        // ── AI fallback (Ollama) ──
        System.out.println("🧠 Ollama (" + OLLAMA_MODEL + ") se puch raha hoon...");
        String response = askOllama(input);
        speak(response);

        // Update history
        chatHistory.add(new String[]{"user", input});
        chatHistory.add(new String[]{"assistant", response});
        if (chatHistory.size() > 20) {
            chatHistory.remove(0);
            chatHistory.remove(0);
        }
    }

    // ─────────────────────────────────────────
    //  OLLAMA API CALL  (local, no API key needed)
    // ─────────────────────────────────────────
    private static String askOllama(String userInput) {
        try {
            // Build messages JSON array manually
            StringBuilder messagesJson = new StringBuilder("[");

            // System message
            messagesJson.append("{\"role\":\"system\",\"content\":\"")
                        .append(escapeJson(SYSTEM_PROMPT))
                        .append("\"}");

            // Chat history
            for (String[] msg : chatHistory) {
                messagesJson.append(",{\"role\":\"").append(msg[0])
                            .append("\",\"content\":\"").append(escapeJson(msg[1]))
                            .append("\"}");
            }

            // Current user message
            messagesJson.append(",{\"role\":\"user\",\"content\":\"")
                        .append(escapeJson(userInput))
                        .append("\"}]");

            // Full request body
            // stream:false → ek hi JSON response milega (streaming nahi)
            String body = "{\"model\":\"" + OLLAMA_MODEL + "\"," +
                          "\"messages\":" + messagesJson + "," +
                          "\"stream\":false}";

            // HTTP Request to local Ollama
            URL url = new URL(OLLAMA_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(60000); // local model slow ho sakta hai
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            InputStream is = (status == 200) ? conn.getInputStream() : conn.getErrorStream();

            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }

            String responseJson = sb.toString();

            if (status == 200) {
                return extractOllamaContent(responseJson);
            } else {
                System.out.println("Ollama Error " + status + ": " + responseJson);
                return "Ollama se jawab nahi aaya. 'ollama serve' chal raha hai?";
            }

        } catch (ConnectException e) {
            return "Ollama connect nahi hua! Terminal mein 'ollama serve' run karo pehle.";
        } catch (SocketTimeoutException e) {
            return "Ollama timeout. Model bada hai ya busy hai, thoda wait karo.";
        } catch (Exception e) {
            System.out.println("Exception: " + e.getMessage());
            return "Kuch gadbad ho gayi: " + e.getMessage();
        }
    }

    // ─────────────────────────────────────────
    //  JSON EXTRACT for Ollama response
    //  Ollama response format:
    //  {"message":{"role":"assistant","content":"..."}, ...}
    // ─────────────────────────────────────────
    private static String extractOllamaContent(String json) {
        // Ollama /api/chat response mein "message":{"content":"..."} hota hai
        Pattern p = Pattern.compile("\"message\"\\s*:\\s*\\{[^}]*\"content\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
        Matcher m = p.matcher(json);
        if (m.find()) {
            String content = m.group(1);
            content = content.replace("\\n", " ")
                             .replace("\\r", "")
                             .replace("\\t", " ")
                             .replace("\\\"", "\"")
                             .replace("\\\\", "\\");
            // Remove markdown
            content = content.replaceAll("[*_#>`|\\[\\]{}]", "");
            content = content.replaceAll("\\s{2,}", " ").trim();
            return content;
        }
        return "Jawab parse nahi hua.";
    }

    // ─────────────────────────────────────────
    //  SPEAK (Edge TTS - Natural Hindi Voice)
    //  Voice: hi-IN-MadhurNeural (Male Hindi)
    //  Change kar sakte ho:
    //    Female Hindi → hi-IN-SwaraNeural
    //    Male English → en-US-GuyNeural
    // ─────────────────────────────────────────
    private static final String EDGE_TTS_VOICE = "hi-IN-MadhurNeural";

    private static void speak(String text) {
        System.out.println("\n🤖 Jarvis: " + text + "\n");
        try {
            String tmpFile = System.getProperty("java.io.tmpdir") + "jarvis_tts.mp3";
            String safeText = text.replace("\"", "'").replace("\n", " ");

            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                // Step 1: edge-tts se MP3 banao
                Process p1 = new ProcessBuilder(
                    "cmd.exe", "/c",
                    "python -m edge_tts --voice " + EDGE_TTS_VOICE +
                    " --text \"" + safeText + "\" --write-media \"" + tmpFile + "\""
                ).redirectErrorStream(true).start();
                p1.waitFor();

                // Step 2: start /wait se play karo
                new ProcessBuilder(
                    "cmd.exe", "/c",
                    "start /wait \"\" \"" + tmpFile + "\""
                ).redirectErrorStream(true).start().waitFor();

            } else if (os.contains("mac")) {
                new ProcessBuilder("sh", "-c",
                    "python3 -m edge_tts --voice " + EDGE_TTS_VOICE +
                    " --text \"" + safeText + "\" --write-media \"" + tmpFile + "\" && afplay \"" + tmpFile + "\""
                ).redirectErrorStream(true).start().waitFor();

            } else {
                new ProcessBuilder("sh", "-c",
                    "python3 -m edge_tts --voice " + EDGE_TTS_VOICE +
                    " --text \"" + safeText + "\" --write-media \"" + tmpFile + "\" && " +
                    "(mpg123 \"" + tmpFile + "\" 2>/dev/null || ffplay -nodisp -autoexit \"" + tmpFile + "\")"
                ).redirectErrorStream(true).start().waitFor();
            }
        } catch (Exception e) {
            System.out.println("Voice error: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────
    //  SYSTEM UTILITIES
    // ─────────────────────────────────────────
    private static void openApp(String app) {
        String os = System.getProperty("os.name").toLowerCase();
        speak(app + " khol raha hoon.");
        if (os.contains("win")) {
            runCommandSilent("start " + app);
        } else if (os.contains("mac")) {
            runCommandSilent("open -a " + app);
        } else {
            runCommandSilent(app + " &");
        }
    }

    private static void openURL(String url) {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                Runtime.getRuntime().exec("rundll32 url.dll,FileProtocolHandler " + url);
            } else if (os.contains("mac")) {
                Runtime.getRuntime().exec("open " + url);
            } else {
                Runtime.getRuntime().exec("xdg-open " + url);
            }
        } catch (Exception e) {
            System.out.println("URL open nahi hua: " + e.getMessage());
        }
    }

    private static void runCommand(String cmd) {
        try {
            Runtime.getRuntime().exec(cmd);
        } catch (Exception e) {
            System.out.println("Command failed: " + e.getMessage());
        }
    }

    private static void runCommandSilent(String cmd) {
        try {
            String[] command = System.getProperty("os.name").toLowerCase().contains("win")
                ? new String[]{"cmd.exe", "/c", cmd}
                : new String[]{"sh", "-c", cmd};
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            pb.start();
        } catch (Exception ignored) {}
    }

    private static void clearScreen() {
        try {
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } else {
                System.out.print("\033[H\033[2J");
                System.out.flush();
            }
        } catch (Exception ignored) {}
        printBanner();
    }

    // ─────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────
    private static boolean matches(String input, String pattern) {
        return Pattern.compile(pattern).matcher(input).find();
    }

    private static String encode(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); }
        catch (Exception e) { return s; }
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // ─────────────────────────────────────────
    //  UI
    // ─────────────────────────────────────────
    private static void printBanner() {
        System.out.println();
        System.out.println("  ╔══════════════════════════════════════════╗");
        System.out.println("  ║       JARVIS - AI Assistant (Java)       ║");
        System.out.println("  ║       Powered by Ollama (Local AI)       ║");
        System.out.println("  ╚══════════════════════════════════════════╝");
        System.out.println();
        System.out.println("  Model: " + OLLAMA_MODEL);
        System.out.println("  Type karke baat karo. 'help' likho commands ke liye.");
        System.out.println();
        System.out.println("  ⚡ Make sure Ollama chal raha ho:");
        System.out.println("     → ollama serve");
        System.out.println("     → ollama list  (installed models dekhne ke liye)");
        System.out.println();
    }

    private static void printHelp() {
        System.out.println();
        System.out.println("  ┌─────────────────────────────────────────┐");
        System.out.println("  │            JARVIS COMMANDS               │");
        System.out.println("  ├─────────────────────────────────────────┤");
        System.out.println("  │ open chrome     → Chrome browser         │");
        System.out.println("  │ open notepad    → Notepad                │");
        System.out.println("  │ open calculator → Calculator             │");
        System.out.println("  │ search <query>  → Google search          │");
        System.out.println("  │ youtube <query> → YouTube search         │");
        System.out.println("  │ time / date     → Current time/date      │");
        System.out.println("  │ clear           → Screen saaf karo       │");
        System.out.println("  │ shutdown        → PC band karo           │");
        System.out.println("  │ restart         → PC restart karo        │");
        System.out.println("  │ exit / bye      → Jarvis band karo       │");
        System.out.println("  │ <koi bhi sawaal>→ Ollama AI se poochho   │");
        System.out.println("  └─────────────────────────────────────────┘");
        System.out.println();
    }
}