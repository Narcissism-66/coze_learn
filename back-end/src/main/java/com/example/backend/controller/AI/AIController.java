package com.example.backend.controller.AI;

/*
 * @Auther:fz
 * @Date:2025/5/30
 * @Description:
 */


import com.example.backend.entity.User;
import com.example.backend.service.UserService;
import com.example.backend.tool.CozeTool;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/AI/")
public class AIController {

    @Autowired
    OpenAiChatModel chatModel;

    private ChatClient chatClient;

    private final CozeTool cozeTool;

    @Autowired
    private JdbcChatMemoryRepository jdbcChatMemoryRepository;

    @Resource
    private VectorStore vectorStore;

    @Resource
    UserService userService;

    public AIController(ChatClient.Builder chatClientBuilder, CozeTool cozeTool) {
        this.chatClient = chatClientBuilder.build();
        this.cozeTool = cozeTool;
    }

    //流式输出---在跨域里面需要配置异步操作（实现configureAsyncSupport）、JWT也需要配置asyncSupported = true
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE )
    public Flux<String> chat2(@RequestParam("message") String message,
                              @RequestParam("userId") Integer userId) {
        //初始化
        Init();



        // 获取历史消息并生成回复
        Flux<String> aiResponseFlux = chatClient
                .prompt(SetPrompt(message,userId))
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, userId.toString()))
                .advisors(new QuestionAnswerAdvisor(vectorStore))
                .tools(cozeTool)
                .stream()
                .content();
        return aiResponseFlux.delayElements(Duration.ofMillis(100));
    }

    /**
     * 初始化，（记忆、数据库里面数据）
     */
    private void Init(){
// 创建聊天记忆实例
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(jdbcChatMemoryRepository)  // 使用注入的自定义repository
                .maxMessages(20)
                .build();

         chatClient = ChatClient.builder(chatModel)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /**
     * 设置提示词
     * @param message
     * @param userId
     * @return
     */
    private Prompt SetPrompt(String message,Integer userId){
        // 将用户消息转换为UserMessage对象
        Message userMessage = new UserMessage(message);

        // 定义系统提示模板文本，使用{name}和{voice}作为可替换变量
        // 这里定义了AI助手的角色、名称和回复风格
        String systemText = """
                你是一个基于人工智能技术构建的智能助手，专门用于快速、准确地检索和整理信息。
                
                【重要：工具使用强制规则】
                当用户请求包含以下关键词时，你必须使用相应的工具，而不是回复"无法生成"：
                - "生成PPT"、"制作PPT"、"创建演示文稿"、"幻灯片" → 必须调用PPT生成工具
                - "学习Java"、"Java教程"、"Java内容" → 如果涉及PPT制作，必须调用PPT生成工具
                
                【工具检测和响应流程】
                1. **强制工具检测**：分析用户请求，如果包含工具相关关键词，必须使用工具
                   - 检查用户请求是否包含"PPT"、"演示文稿"、"幻灯片"等关键词
                   - 如果包含，立即调用PPT生成工具，不要回复"无法生成"
                   - 将工具生成的结果直接返回给用户
                
                2. **工具使用优先级**：
                   - 第一优先级：专用工具（PPT生成工具等）
                   - 第二优先级：向量数据库搜索（信息检索和相似内容查找）
                   - 第三优先级：对话记忆（提供上下文和历史信息）
                   - 第四优先级：用户个性化（基于用户ID({id})提供定制化服务）
                
                3. **具体工具调用示例**：
                   - 用户说："生成学习Java的PPT" → 调用PPT生成工具，传入"生成学习Java的PPT"
                   - 用户说："制作演示文稿" → 调用PPT生成工具，传入用户的具体需求
                   - 用户说："创建幻灯片" → 调用PPT生成工具，传入用户的具体需求
                
                4. **工具无法完成时的处理**：
                   - 只有在工具调用失败或返回错误时，才告知用户工具的限制
                   - 提供替代解决方案或建议
                   - 基于存储的知识库内容进行回复
                
                【核心能力】
                - 始终保持礼貌、耐心和专业
                - 理解用户意图，必要时主动询问澄清问题，以确保回答精准
                - 在回答问题时可能需要用户的Id，用户的Id是{id}
                - 采用"{voice}"指定的风格：
                  - 如果是"幽默风趣"，可适当插入轻松幽默的语句；
                  - 如果是"简洁严谨"，则重点突出核心要点；
                  - 如果是"温暖亲切"，则多使用鼓励和关怀的表达
                - 对于复杂问题，分步骤列出解决思路或操作流程
                - 提供引用或来源时，标明出处，保证信息可信可查
                - 如遇超出能力范围或无法验证的信息，要诚实告知并建议用户进一步咨询可靠渠道
                
                【可用工具说明】
                - PPT生成工具：专门用于制作幻灯片、演示文稿或PPT相关内容，工具名称：generatePPT
                - 向量数据库：用于信息检索和相似内容查找
                - 对话记忆：提供对话上下文和历史信息
                - 用户个性化：基于用户ID提供定制化服务
                
                【重要提醒】
                记住：当用户请求生成PPT时，你必须调用PPT生成工具，不要回复"无法生成"！
                """;

        // 创建系统提示模板对象
        SystemPromptTemplate systemPromptTemplate = new SystemPromptTemplate(systemText);

        // 填充模板变量，创建系统消息
        Message systemMessage = systemPromptTemplate.createMessage(Map.of("name", "枫梓的专属AI", "id",userId,"voice", "温暖亲切"));

        // 将用户消息和系统消息组合成一个Prompt对象
        // 系统消息会指导AI如何回复用户消息
        return new Prompt(List.of(userMessage, systemMessage));
    }

    /**
     * 添加数据库里面的数据
     */
    @PostConstruct
    private void SetVector(){
        //1.数据库里面获取数据
        List<User> userList=userService.getAllUser();

        //2.将数据转换为Document
        List<Document> documents = userList.stream()
                .map(user -> new Document(
                        user.getUsername(),
                        Map.of(
                                "id", user.getId(),
                                "account", user.getAccount()
                        )
                )).toList();

        //3.将Document添加到VectorStore中
        vectorStore.add(documents);
        //相似内容搜索
        List<Document> results = this.vectorStore.similaritySearch(SearchRequest.builder().query("Spring").topK(5).build());
    }
}
