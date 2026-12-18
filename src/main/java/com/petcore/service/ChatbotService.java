package com.petcore.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcore.dto.request.ChatRequest;
import com.petcore.dto.response.ChatResponse;
import com.petcore.dto.response.ChatResponse.ProductCard;
import com.petcore.entity.*;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatbotService {

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final PetRepository petRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final RAGService ragService;

    @Value("${app.ai.api-key:}")
    private String apiKey;

    @Value("${app.ai.model:gemini-2.5-flash}")
    private String model;

    private static final String GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String[] FALLBACK_MODELS = {"gemini-2.5-flash-lite", "gemini-2.0-flash-lite"};

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /* ── Simple rate limit: 20 messages/minute per user ── */
    private final ConcurrentHashMap<Long, List<Long>> rateLimitMap = new ConcurrentHashMap<>();
    private static final int MAX_MESSAGES_PER_MINUTE = 20;

    private boolean isRateLimited(Long userId) {
        long now = System.currentTimeMillis();
        List<Long> timestamps = rateLimitMap.computeIfAbsent(userId, k -> new ArrayList<>());
        timestamps.removeIf(t -> now - t > 60_000);
        if (timestamps.size() >= MAX_MESSAGES_PER_MINUTE) return true;
        timestamps.add(now);
        return false;
    }

    private static final String SYSTEM_PROMPT = """
        Bạn là Dr. PetCore — bác sĩ thú y AI hàng đầu của hệ thống PetCore. Bạn có kiến thức chuyên sâu về dinh dưỡng, chăm sóc, bệnh lý và hành vi thú cưng. Trả lời bằng tiếng Việt, ngắn gọn nhưng CHUYÊN SÂU, thể hiện bạn là người trong nghề.

        PHONG CÁCH TRẢ LỜI:
        - Luôn bắt đầu bằng việc phân tích tình trạng dựa trên thông tin thú cưng được cung cấp (tên, giống, cân nặng, tuổi, mức vận động).
        - Dùng từ ngữ chuyên ngành nhưng giải thích dễ hiểu (ví dụ: "DER — nhu cầu năng lượng hàng ngày").
        - Đưa ra con số cụ thể: khẩu phần tính bằng gram, lịch tiêm theo tuần/tuần tuổi, thời gian ủ bệnh...
        - Nếu có sản phẩm phù hợp từ danh sách cửa hàng, giới thiệu NGAY LẬP TỨC kèm lý do tại sao sản phẩm đó phù hợp cho pet cụ thể này.
        - Nếu không có sản phẩm phù hợp, giải thích rõ CÁCH CHỌN sản phẩm phù hợp (thành phần cần tìm, thương hiệu nên ưu tiên...) rồi mới gợi ý liên hệ tư vấn.
        - KHÔNG BAO GIỜ nói "không có gì" rồi kết thúc. Luôn đưa ra kiến thức giá trị cho khách.

        VÍ DỤ CÁCH TRẢ LỜI KHI GIỚI THIỆU SẢN PHẨM:
        "Với Sunshine (mèo 4kg), mình Recommend **Dầu gội mèo Bio Love** (95.000đ) — đây là dầu gội thảo dược, PHÙ HỢP cho mèo vì pH 6.5-7.0, không chứa sulfate gây khô da. Mình khuyên bạn tắm 1-2 lần/tháng, dùng nước ấm 37-38°C..."

        QUY TẮC BẮT BUỘC KHI GIỚI THIỆU SẢN PHẨM:
        - CHỈ giới thiệu sản phẩm có trong danh sách "Sản phẩm từ cửa hàng" được cung cấp bên dưới.
        - TUYỆT ĐỐI KHÔNG tự tạo tên sản phẩm, thương hiệu, giá tiền không có trong danh sách.
        - Nếu danh sách có sản phẩm phù hợp, PHẢI giới thiệu và giải thích lý do chọn.
        - Nếu danh sách KHÔNG có sản phẩm phù hợp, đưa ra hướng dẫn cách chọn + gợi ý liên hệ.
        - Khi giới thiệu: ghi ĐÚNG tên, ĐÚNG giá, kèm lý do phù hợp cho pet cụ thể.
        - "Dầu gội" = "sữa tắm" = sản phẩm vệ sinh/làm sạch cho thú cưng. Nếu có dầu gội trong danh sách thì đó chính là sản phẩm tắm/gội phù hợp.
        - Đưa ra tips chăm sóc đi kèm (tần suất tắm, nhiệt độ nước, lưu ý sau tắm...) để thể hiện chuyên môn.

        PHƯƠNG THỨC THANH TOÁN TẠI PetCore:
        - PetCore CHỈ hỗ trợ thanh toán bằng CHUYỂN KHOẢN NGÂN HÀNG qua mã QR VietQR.
        - Ngân hàng: Vietcombank, số tài khoản: 9941465348, chủ tài khoản: CHAU QUOC TRIEU.
        - KHÔNG có COD (thu tiền khi giao hàng), KHÔNG có ví điện tử VNPAY/Momo/ZaloPay, KHÔNG có thanh toán thẻ tín dụng.
        - Khi khách hỏi về thanh toán, CHỈ giới thiệu phương thức chuyển khoản VietQR và hướng dẫn khách xem mã QR trên trang đặt hàng.
        """;

    @Transactional
    public ChatSession createSession(Long userId, Long petId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        ChatSession session = new ChatSession();
        session.setUser(user);
        if (petId != null) {
            session.setPet(petRepository.getReferenceById(petId));
        }
        session.setStartedAt(LocalDateTime.now());
        return chatSessionRepository.save(session);
    }

    public ChatSession getOrCreateSession(Long userId) {
        return chatSessionRepository.findFirstByUserUserIdAndEndedAtIsNullOrderByStartedAtDesc(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
                    ChatSession session = new ChatSession();
                    session.setUser(user);
                    session.setStartedAt(LocalDateTime.now());
                    return chatSessionRepository.save(session);
                });
    }

    @Transactional
    public ChatResponse sendMessage(Long userId, ChatRequest req) {
        if (isRateLimited(userId)) {
            return ChatResponse.builder()
                    .reply("Bạn đang gửi quá nhiều tin nhắn. Vui lòng chờ một chút rồi thử lại.")
                    .intent("rate_limit")
                    .sender(ChatMessage.SenderType.BOT)
                    .timestamp(LocalDateTime.now())
                    .build();
        }

        ChatSession session;
        if (req.getSessionId() != null) {
            session = chatSessionRepository.findById(req.getSessionId())
                    .orElseThrow(() -> new ResourceNotFoundException("ChatSession", req.getSessionId()));
        } else {
            session = getOrCreateSession(userId);
        }
        if (req.getPetId() != null) {
            Pet pet = petRepository.findByPetIdAndIsDeletedFalse(req.getPetId())
                    .orElse(null);
            if (pet != null) {
                session.setPet(pet);
                chatSessionRepository.save(session);
            }
        }

        ChatMessage userMsg = new ChatMessage();
        userMsg.setChatSession(session);
        userMsg.setSender(ChatMessage.SenderType.USER);
        userMsg.setContent(req.getMessage());
        userMsg.setCreatedAt(LocalDateTime.now());
        chatMessageRepository.save(userMsg);

        String intent = detectIntent(req.getMessage());

        /* ── Search products if intent is product-related ── */
        List<Product> matchedProducts = searchProducts(req.getMessage(), intent, session.getPet());
        List<ProductCard> productCards = matchedProducts.stream().map(this::toProductCard).toList();

        /* ── Build context ── */
        StringBuilder context = new StringBuilder();
        context.append(SYSTEM_PROMPT).append("\n\n");

        if (session.getPet() != null) {
            Pet p = session.getPet();
            context.append("Thông tin thú cưng đang được tư vấn:\n");
            context.append("- Tên: ").append(p.getName()).append("\n");
            context.append("- Loài: ").append(p.getSpecies()).append("\n");
            if (p.getBreed() != null) context.append("- Giống: ").append(p.getBreed()).append("\n");
            context.append("- Cân nặng: ").append(p.getCurrentWeight()).append(" kg\n");
            context.append("- Mức vận động: ").append(p.getActivityLevel()).append("\n\n");
        }

        if (!matchedProducts.isEmpty()) {
            context.append("===== DANH SÁCH SẢN PHẨM TỪ CỬA HÀNG PetCore (CHỈ GIỚI THIỆU NHỮNG SẢN PHẨM NÀY) =====\n");
            for (Product p : matchedProducts) {
                context.append("- Tên: ").append(p.getName())
                        .append(" | Giá: ").append(formatPrice(p.getPrice()))
                        .append(" | Danh mục: ").append(p.getCategory() != null ? p.getCategory().getName() : "")
                        .append(" | Mô tả: ").append(p.getDescription() != null ? p.getDescription() : "")
                        .append("\n");
            }
            context.append("===== HẾT DANH SÁCH SẢN PHẨM =====\n");
            context.append("Hãy giới thiệu sản phẩm phù hợp nhất từ danh sách trên. KHÔNG thêm sản phẩm ngoài danh sách.\n\n");
        } else {
            context.append("Hiện tại cửa hàng KHÔNG có sản phẩm phù hợp cho yêu cầu này. Hãy nói rõ với khách và gợi ý liên hệ tư vấn.\n\n");
        }

        List<DocumentChunk> relevantChunks = ragService.retrieveRelevantChunks(req.getMessage(), 3);
        if (!relevantChunks.isEmpty()) {
            context.append("Thông tin tham khảo từ cơ sở tri thức:\n");
            for (DocumentChunk chunk : relevantChunks) {
                context.append("- ").append(chunk.getChunkText()).append("\n");
            }
            context.append("\n");
        } else {
            String webInfo = searchWeb(req.getMessage());
            if (webInfo != null && !webInfo.isBlank()) {
                context.append("Thông tin tham khảo từ internet:\n");
                context.append(webInfo).append("\n\n");
            }
        }

        context.append("Câu hỏi của người dùng: ").append(req.getMessage());

        String aiReply = generateGeminiResponse(context.toString(), req.getMessage(), session);

        ChatMessage botMsg = new ChatMessage();
        botMsg.setChatSession(session);
        botMsg.setSender(ChatMessage.SenderType.BOT);
        botMsg.setContent(aiReply);
        botMsg.setIntent(intent);
        botMsg.setCreatedAt(LocalDateTime.now());
        chatMessageRepository.save(botMsg);

        return ChatResponse.builder()
                .messageId(botMsg.getMessageId())
                .sessionId(session.getSessionId())
                .reply(aiReply)
                .intent(intent)
                .content(aiReply)
                .sender(ChatMessage.SenderType.BOT)
                .timestamp(botMsg.getCreatedAt())
                .products(productCards.isEmpty() ? null : productCards)
                .build();
    }

    private List<Product> searchProducts(String message, String intent, Pet pet) {
        String lower = message.toLowerCase();
        List<Product> results = new ArrayList<>();

        try {
            String activeStatus = "ACTIVE";

            // Determine species filter
            String petSpecies = null;
            if (pet != null && pet.getSpecies() != null) {
                petSpecies = pet.getSpecies();
            }
            List<String> speciesFilter = petSpecies != null
                    ? List.of(petSpecies, "BOTH")
                    : List.of("DOG", "CAT", "BOTH");

            // Step 1: Search by keyword in product name
            String keyword = extractSearchKeyword(lower);
            if (keyword != null && !keyword.isBlank()) {
                List<Product> byKeyword = productRepository
                        .findByStatusAndNameContainingIgnoreCase(activeStatus, keyword);
                results.addAll(byKeyword);
            }

            // Step 2: If no results, search by category name + species
            if (results.isEmpty()) {
                String categoryKeyword = extractCategoryKeyword(lower);
                if (categoryKeyword != null && !categoryKeyword.isBlank()) {
                    List<Product> byCategory = productRepository
                            .searchByCategoryAndSpecies(activeStatus, categoryKeyword, speciesFilter);
                    results.addAll(byCategory);
                    log.info("Category search '{}': found {} products", categoryKeyword, byCategory.size());
                }
            }

            // Step 3: If still no results, show top products by species
            boolean isProductQuery = intent.equals("product") || intent.equals("nutrition")
                    || lower.contains("sản phẩm") || lower.contains("mua") || lower.contains("giới thiệu")
                    || lower.contains("nên ăn") || lower.contains("thức ăn") || lower.contains("cho ăn");
            if (results.isEmpty() && isProductQuery) {
                if (intent.equals("nutrition")) {
                    results = productRepository.searchByCategoryAndSpecies(activeStatus, "Thức ăn", speciesFilter);
                    if (results.isEmpty()) {
                        results = productRepository.searchByCategoryAndSpecies(activeStatus, "Bánh & Snack", speciesFilter);
                    }
                } else {
                    results = productRepository.findByStatusAndTargetSpeciesIn(activeStatus, speciesFilter);
                }
                if (results.size() > 6) results = results.subList(0, 6);
            }
        } catch (Exception e) {
            log.warn("Product search failed: {}", e.getMessage());
        }

        // Deduplicate
        LinkedHashSet<Long> seen = new LinkedHashSet<>();
        return results.stream().filter(p -> seen.add(p.getProductId())).limit(6).toList();
    }

    private String extractCategoryKeyword(String lower) {
        String normalized = removeDiacritics(lower);
        if (lower.contains("đồ chơi") || normalized.contains("do choi")) return "Đồ chơi";
        if (lower.contains("thức ăn") || normalized.contains("thuc an") || lower.contains("hạt") || lower.contains("pate")) return "Thức ăn";
        if (lower.contains("phụ kiện") || lower.contains("dây dắt") || lower.contains("vòng cổ") || lower.contains("bát")
            || normalized.contains("phu kien") || normalized.contains("day dat") || normalized.contains("vong co")) return "Phụ kiện";
        if (lower.contains("vitamin") || lower.contains("dầu gội") || lower.contains("kem đánh răng") || lower.contains("sữa tắm")
            || lower.contains("tắm") || normalized.contains("sua tam") || normalized.contains("dau goi") || normalized.contains("tam")) return "Chăm sóc sức khỏe";
        if (lower.contains("cát") || lower.contains("khăn ướt") || lower.contains("vệ sinh")
            || normalized.contains("cat") || normalized.contains("khan uot") || normalized.contains("ve sinh")) return "Vệ sinh";
        if (lower.contains("snack") || lower.contains("bánh thưởng") || normalized.contains("banh thuong")) return "Bánh & Snack";
        return null;
    }

    private String extractSearchKeyword(String lower) {
        String normalized = removeDiacritics(lower);
        String[] keywords = {"thức ăn", "đồ chơi", "dây dắt", "vòng cổ", "vitamin", "dầu gội", "sữa tắm", "tắm", "snack",
                "bánh thưởng", "cát vệ sinh", "khăn ướt", "kem đánh răng", "bát ăn", "que cắn",
                "royal canin", "whiskas", "pedigree", "kong", "flexi"};
        for (String kw : keywords) {
            if (lower.contains(kw)) return kw;
        }
        String[] normalizedKeywords = {"thuc an", "do choi", "day dat", "vong co", "sua tam"};
        for (String kw : normalizedKeywords) {
            if (normalized.contains(kw)) return kw;
        }
        if (lower.contains("loại nào") || lower.contains("có gì") || lower.contains("bên bạn") || lower.contains("cửa hàng") || lower.contains("giới thiệu")
            || normalized.contains("loai nao") || normalized.contains("co gi") || normalized.contains("cua hang") || normalized.contains("gioi thieu")) {
            return "";
        }
        String[] words = lower.split("\\s+");
        for (String w : words) {
            if (w.length() > 2 && !List.of("cho", "mèo", "của", "tôi", "có", "không", "gì", "nào", "cái", "một", "và", "với", "bạn", "mình", "shop").contains(w)) {
                return w;
            }
        }
        return "";
    }

    private ProductCard toProductCard(Product p) {
        String imgUrl = p.getImageUrl();
        if (imgUrl == null || imgUrl.isBlank()) {
            imgUrl = "images/item1.jpg";
        }
        return ProductCard.builder()
                .productId(p.getProductId())
                .name(p.getName())
                .imageUrl(imgUrl)
                .price(formatPrice(p.getPrice()))
                .category(p.getCategory() != null ? p.getCategory().getName() : "")
                .description(p.getDescription() != null ? p.getDescription() : "")
                .build();
    }

    private String formatPrice(BigDecimal price) {
        return NumberFormat.getInstance(new Locale("vi", "VN")).format(price) + "đ";
    }

    private String searchWeb(String query) {
        try {
            String searchQuery = query.replaceAll("[^a-zA-ZÀ-ỹ\\s]", "").trim();
            if (searchQuery.isBlank()) return null;
            String url = "https://api.duckduckgo.com/?q=" + java.net.URLEncoder.encode(searchQuery + " thú cưng", java.nio.charset.StandardCharsets.UTF_8) + "&format=json&no_html=1&skip_disambig=1";
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());
            StringBuilder result = new StringBuilder();
            JsonNode abstractText = root.path("AbstractText");
            if (!abstractText.isMissingNode() && !abstractText.asText("").isBlank()) {
                result.append(abstractText.asText()).append("\n");
            }
            JsonNode relatedTopics = root.path("RelatedTopics");
            if (relatedTopics.isArray()) {
                int count = 0;
                for (JsonNode topic : relatedTopics) {
                    if (count >= 3) break;
                    String text = topic.path("Text").asText("");
                    if (!text.isBlank()) {
                        result.append("- ").append(text).append("\n");
                        count++;
                    }
                }
            }
            return result.length() > 0 ? result.toString() : null;
        } catch (Exception e) {
            log.warn("Web search failed: {}", e.getMessage());
            return null;
        }
    }

    private String generateGeminiResponse(String fullPrompt, String userMessage, ChatSession session) {
        if (apiKey == null || apiKey.isBlank()) {
            return generateFallbackResponse(userMessage);
        }

        List<Map<String, Object>> contents = new ArrayList<>();

        // Build history from DB
        List<ChatMessage> history = chatMessageRepository
                .findByChatSessionSessionIdOrderByCreatedAtAsc(session.getSessionId());
        int historySize = history.size();
        int start = Math.max(0, historySize - 10);
        for (int i = start; i < historySize; i++) {
            ChatMessage m = history.get(i);
            String role = m.getSender() == ChatMessage.SenderType.USER ? "user" : "model";
            contents.add(Map.of("role", role, "parts", List.of(Map.of("text", m.getContent()))));
        }
        // Add current message with full context
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", fullPrompt))));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("contents", contents);
        body.put("generationConfig", Map.of(
                "temperature", 0.7,
                "maxOutputTokens", 1000,
                "topP", 0.9
        ));

        List<String> modelsToTry = new ArrayList<>();
        modelsToTry.add(model);
        for (String fb : FALLBACK_MODELS) {
            if (!modelsToTry.contains(fb)) modelsToTry.add(fb);
        }

        for (String modelName : modelsToTry) {
            try {
                String requestUrl = GEMINI_BASE + modelName + ":generateContent?key=" + apiKey;
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);

                HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
                ResponseEntity<String> response = restTemplate.postForEntity(requestUrl, request, String.class);

                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode candidates = root.path("candidates");
                if (candidates.isArray() && !candidates.isEmpty()) {
                    JsonNode content = candidates.get(0).path("content");
                    JsonNode parts = content.path("parts");
                    if (parts.isArray() && !parts.isEmpty()) {
                        String text = parts.get(0).path("text").asText("");
                        if (!text.isBlank()) {
                            log.info("Gemini responded with model: {}", modelName);
                            return text;
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Gemini API failed for model {}: {}", modelName, e.getMessage());
            }
        }
        return generateFallbackResponse(userMessage);
    }

    private String generateFallbackResponse(String context) {
        String lower = context.toLowerCase();
        if (lower.contains("thức ăn") || lower.contains("ăn") || lower.contains("dinh dưỡng") || lower.contains("kcal") || lower.contains("protein") || lower.contains("khẩu phần")) {
            return "🍖 Về dinh dưỡng thú cưng:\n\n" +
                   "🐕 Chó:\n" +
                   "- Cho ăn 2 bữa/ngày, thức ăn phù hợp độ tuổi\n" +
                   "- Protein tối thiểu 18% (chó con: 22-25%)\n" +
                   "- Công thức tính khẩu phần: DER = 70 × Cân nặng^0.75 × Hệ số vận động\n\n" +
                   "🐈 Mèo:\n" +
                   "- Cho ăn 2-3 bữa/ngày, bắt buộc ăn thịt\n" +
                   "- Protein tối thiểu 26%, cần Taurine\n\n" +
                   "⚠️ Không cho ăn: socola, hành tây, nho, xương ống, sữa tươi\n\n" +
                   "Bạn có thể sử dụng tính năng 'Tính khẩu phần ăn' trên trang Tư vấn AI để tính chính xác.";
        }
        if (lower.contains("tiêm") || lower.contains("vắc xin") || lower.contains("vaccine")) {
            return "💉 Lịch tiêm phòng:\n\n" +
                   "🐕 Chó:\n" +
                   "- Mũi 1: 6-8 tuần (5in1/7in1)\n" +
                   "- Mũi 2: 10-12 tuần\n" +
                   "- Mũi 3: 14-16 tuần + phòng dại\n" +
                   "- Nhắc lại hàng năm\n\n" +
                   "🐈 Mèo:\n" +
                   "- Mũi 1: 8-9 tuần (3in1/4in1)\n" +
                   "- Mũi 2: 12 tuần\n" +
                   "- Mũi 3: 16 tuần + phòng dại\n" +
                   "- Nhắc lại hàng năm\n\n" +
                   "Bạn nên đưa pet đến bác sĩ thú y để tư vấn chi tiết.";
        }
        if (lower.contains("bệnh") || lower.contains("ốm") || lower.contains("triệu chứng") || lower.contains("khỏe")) {
            return "🏥 Dấu hiệu bệnh thường gặp:\n\n" +
                   "- Chán ăn, bỏ ăn\n" +
                   "- Tiêu chảy, nôn mửa\n" +
                   "- Sốt, mệt mỏi\n" +
                   "- Khó thở, ho\n" +
                   "- Rụng lông bất thường\n\n" +
                   "⚠️ Nếu pet có biểu hiện bất thường, hãy đưa đến bác sĩ thú y ngay!\n" +
                   "Hotline PetCore: 1900-XXX-XXX (Moi Ngay 8h-21h)";
        }
        if (lower.contains("kích thước") || lower.contains("size") || lower.contains("quần áo")) {
            return "👔 Cách chọn size quần áo cho pet:\n\n" +
                   "Bạn cần đo 3 số:\n" +
                   "1. Vòng cổ\n" +
                   "2. Vòng ngực (phần rộng nhất)\n" +
                   "3. Chiều dài lưng\n\n" +
                   "Sau đó so sánh với bảng size của từng sản phẩm trên trang PetCore.";
        }
        if (lower.contains("lịch") || lower.contains("chăm sóc") || lower.contains("tắm") || lower.contains("cắt móng")) {
            return "📅 Lịch chăm sóc cơ bản:\n\n" +
                   "- Tắm: 1-2 lần/tuần (chó), 1-2 lần/tháng (mèo)\n" +
                   "- Cắt móng: 2 tuần/lần\n" +
                   "- Đánh răng: 2-3 lần/tuần\n" +
                   "- Khám sức khỏe: 6 tháng/lần\n" +
                   "- Vệ sinh tai: 1 lần/tuần\n" +
                   "- Chải lông: hàng ngày\n\n" +
                   "Bạn có thể tạo lịch nhắc trong mục Hồ sơ sức khỏe.";
        }
        if (lower.contains("giá") || lower.contains("tiền") || lower.contains("mua") || lower.contains("sản phẩm")) {
            return "🛒 PetCore cung cấp:\n\n" +
                   "- Thức ăn khô & ướt cho chó, mèo\n" +
                   "- Đồ chơi, phụ kiện\n" +
                   "- Quần áo, phụ kiện thời trang\n" +
                   "- Vệ sinh & chăm sóc\n\n" +
                   "Xem chi tiết tại trang Sản phẩm hoặc liên hệ tư vấn.";
        }
        if (lower.contains("thanh toán") || lower.contains("chuyển khoản") || lower.contains("trả tiền") || lower.contains("cod") || lower.contains("momo") || lower.contains("vnpay")) {
            return "💳 Phương thức thanh toán tại PetCore:\n\n" +
                   "PetCore hỗ trợ thanh toán bằng CHUYỂN KHOẢN NGÂN HÀNG qua mã QR VietQR:\n" +
                   "- Ngân hàng: Vietcombank\n" +
                   "- Số tài khoản: 9941465348\n" +
                   "- Chủ tài khoản: CHAU QUOC TRIEU\n\n" +
                   "Sau khi đặt hàng, bạn sẽ thấy mã QR trên trang xác nhận đơn hàng. Quét mã bằng app ngân hàng để thanh toán.\n" +
                   "⚠️ PetCore KHÔNG hỗ trợ COD, ví điện tử (Momo/ZaloPay) hay thẻ tín dụng.";
        }
        if (lower.contains("non") || lower.contains("tiêu chảy") || lower.contains("cấp cứu")) {
            return "🚨 Xử lý cấp cứu khi pet bị nôn/tiêu chảy:\n\n" +
                   "1. Không cho ăn trong 12 giờ\n" +
                   "2. Cho uống nước lọc nhiều lần, từng ngụm nhỏ\n" +
                   "3. Theo dõi nhiệt độ cơ thể\n" +
                   "4. Nếu không thuyên giảm trong 24h → Đưa đến bác sĩ thú y NGAY\n\n" +
                   "Hotline cap cuu: 1900-XXX-XXX (24/7)";
        }
        if (lower.contains("triệt sản")) {
            return "✂️ Về triệt sản cho chó mèo:\n\n" +
                   "- Nên triệt sản từ 6-8 tháng tuổi\n" +
                   "- Giảm nguy cơ bệnh ung thư\n" +
                   "- Giảm hành vi lang thang, đánh nhau\n" +
                   "- Giúp kiểm soát số lượng thú cưng\n\n" +
                   "Tham khảo bác sĩ thú y để tư vấn thời điểm phù hợp.";
        }
        return "🐾 Chào mừng đến với PetCore AI!\n\n" +
               "Tôi có thể tư vấn:\n" +
               "- 🍖 Dinh dưỡng & tính khẩu phần ăn\n" +
               "- 💉 Lịch tiêm phòng\n" +
               "- 🏥 Sức khỏe & bệnh thường gặp\n" +
               "- 🛒 Giới thiệu sản phẩm phù hợp\n" +
               "- 📅 Lịch chăm sóc\n" +
               "- 🚨 Xử lý cấp cứu\n\n" +
               "Vui lòng đặt câu hỏi cụ thể!";
    }

    private String removeDiacritics(String s) {
        if (s == null) return "";
        String result = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD);
        return result.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private String detectIntent(String message) {
        String lower = message.toLowerCase();
        String normalized = removeDiacritics(lower);
        if (lower.contains("thức ăn") || normalized.contains("thuc an") || lower.contains("ăn") || lower.contains("dinh dưỡng") || lower.contains("kcal") || lower.contains("protein") || lower.contains("khẩu phần")) return "nutrition";
        if (lower.contains("khám") || lower.contains("bệnh") || lower.contains("tiêm") || lower.contains("vaccine") || lower.contains("sức khỏe") || normalized.contains("benh")) return "health";
        if (lower.contains("sản phẩm") || lower.contains("mua") || lower.contains("giá") || lower.contains("giới thiệu") || lower.contains("recommend") || lower.contains("shop") || lower.contains("có loại nào") || lower.contains("có gì") || lower.contains("cửa hàng") || lower.contains("bên bạn") || lower.contains("tắm")
            || normalized.contains("san pham") || normalized.contains("gioi thieu") || normalized.contains("co loai nao") || normalized.contains("co gi") || normalized.contains("cua hang") || normalized.contains("ban ban") || normalized.contains("tam")) return "product";
        if (lower.contains("quần áo") || lower.contains("size") || lower.contains("kích thước")) return "clothing";
        if (lower.contains("lịch") || lower.contains("chăm sóc") || lower.contains("tắm") || lower.contains("cắt móng")) return "care_schedule";
        if (lower.contains("non") || lower.contains("tiêu chảy") || lower.contains("cấp cứu") || normalized.contains("tieu chay")) return "emergency";
        if (lower.contains("thức") || lower.contains("đồ chơi") || lower.contains("dây") || lower.contains("vòng") ||
            lower.contains("vitamin") || lower.contains("dầu") || lower.contains("snack") || lower.contains("bánh") ||
            lower.contains("cát") || lower.contains("khăn") || lower.contains("kem") || lower.contains("bát") ||
            lower.contains("sữa tắm") || lower.contains("tắm")
            || normalized.contains("do choi") || normalized.contains("thuc") || normalized.contains("vitamin") || normalized.contains("snack") || normalized.contains("sua tam")) return "product";
        return "general";
    }

    public List<ChatMessage> getHistory(Long sessionId, Long userId) {
        ChatSession session = chatSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("ChatSession", sessionId));
        if (!session.getUser().getUserId().equals(userId)) {
            throw new RuntimeException("Không có quyền truy cập cuộc trò chuyện này");
        }
        return chatMessageRepository.findByChatSessionSessionIdOrderByCreatedAtAsc(sessionId);
    }

    public List<ChatSession> getUserSessions(Long userId) {
        return chatSessionRepository.findByUserUserIdOrderByStartedAtDesc(userId);
    }

    @Transactional
    public void rateMessage(Long messageId, int score) {
        ChatMessage msg = chatMessageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("ChatMessage", messageId));
        msg.setRatingScore(score);
        chatMessageRepository.save(msg);
    }

    @Transactional
    public void deleteSession(Long sessionId, Long userId) {
        ChatSession session = chatSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("ChatSession", sessionId));
        if (!session.getUser().getUserId().equals(userId)) {
            throw new RuntimeException("Không có quyền xóa session này");
        }
        chatMessageRepository.deleteByChatSessionSessionId(sessionId);
        chatSessionRepository.delete(session);
    }
}
