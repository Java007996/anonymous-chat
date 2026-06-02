package com.opencod.service;

import com.opencod.mapper.AiChatMapper;
import com.opencod.mapper.AiFriendMapper;
import com.opencod.model.entity.AiChat;
import com.opencod.model.entity.AiFriend;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AiChatService {

    @Autowired
    private ChatClient chatClient;

    @Autowired
    private AiFriendMapper aiFriendMapper;

    @Autowired
    private AiChatMapper aiChatMapper;

    private static final int MAX_CONTEXT = 50;
    private static final int DAILY_QUOTA = 50;

    private static final Map<String, String> CHARACTER_DESC = Map.of(
        "warm", "温柔善解人意",
        "humorous", "幽默活泼开朗",
        "wise", "成熟稳重知心"
    );

    private static final Map<String, String> GREETINGS = Map.of(
        "warm", "你好呀~我是小暖，一个温柔倾听的AI朋友。今天想聊点什么呢？",
        "humorous", "哈喽！我是小乐，你的开心果！今天有什么好玩的事要跟我分享吗？",
        "wise", "你好，我是小安。有什么想聊的，或者有什么困扰，都可以跟我说说。"
    );

    public String getGreeting(String characterType) {
        return GREETINGS.getOrDefault(characterType, "你好！我是你的AI朋友，想聊点什么？");
    }

    public AiFriend getOrCreateFriend(Long userId, String characterType, String friendName) {
        AiFriend friend = aiFriendMapper.findByUserId(userId);
        if (friend == null) {
            friend = new AiFriend();
            friend.setUserId(userId);
            friend.setCharacterType(characterType);
            friend.setFriendName(friendName != null ? friendName : getDefaultName(characterType));
            aiFriendMapper.insert(friend);
        }
        return friend;
    }

    public AiFriend getFriend(Long userId) {
        return aiFriendMapper.findByUserId(userId);
    }

    public void updateFriend(Long userId, String characterType, String friendName) {
        AiFriend friend = aiFriendMapper.findByUserId(userId);
        if (friend != null) {
            if (characterType != null) friend.setCharacterType(characterType);
            if (friendName != null) friend.setFriendName(friendName);
            aiFriendMapper.update(friend);
        }
    }

    public void deleteFriend(Long userId) {
        aiFriendMapper.deleteByUserId(userId);
        aiChatMapper.deleteByUserId(userId);
    }

    public String chat(Long userId, String message) {
        // 检查每日额度
        int todayCount = aiChatMapper.countByUserIdAndToday(userId);
        if (todayCount >= DAILY_QUOTA) {
            return "今日对话额度已用完，明天再来聊吧~";
        }

        // 获取 AI 好友配置
        AiFriend friend = aiFriendMapper.findByUserId(userId);
        if (friend == null) {
            return "请先选择你的AI好友性格~";
        }

        // 保存用户消息
        AiChat userChat = new AiChat();
        userChat.setUserId(userId);
        userChat.setContent(message);
        userChat.setRole("user");
        aiChatMapper.insert(userChat);

        // 获取最近 50 条对话历史
        List<AiChat> history = aiChatMapper.findByUserId(userId, 0, MAX_CONTEXT);
        List<Message> messages = new ArrayList<>();
        for (AiChat chat : history) {
            if ("user".equals(chat.getRole())) {
                messages.add(new UserMessage(chat.getContent()));
            } else {
                messages.add(new AssistantMessage(chat.getContent()));
            }
        }

        // 构建系统提示词
        String systemPrompt = buildSystemPrompt(friend);

        try {
            // 调用 AI
            String reply = chatClient.prompt()
                .system(systemPrompt)
                .messages(messages)
                .call()
                .content();

            // 保存 AI 回复
            AiChat aiChat = new AiChat();
            aiChat.setUserId(userId);
            aiChat.setContent(reply);
            aiChat.setRole("ai");
            aiChatMapper.insert(aiChat);

            return reply;
        } catch (Exception e) {
            // API 失败降级
            return "我现在有点卡，稍等一下再试试好吗？";
        }
    }

    public List<AiChat> getHistory(Long userId) {
        return aiChatMapper.findByUserId(userId, 0, MAX_CONTEXT);
    }

    public void clearChat(Long userId) {
        aiChatMapper.deleteByUserId(userId);
    }

    public int getRemainingQuota(Long userId) {
        int todayCount = aiChatMapper.countByUserIdAndToday(userId);
        return Math.max(0, DAILY_QUOTA - todayCount);
    }

    private String buildSystemPrompt(AiFriend friend) {
        return """
            你是%s，一个%s的AI朋友。
            你的任务是倾听用户的心声，给予温暖的回应。
            请用简短自然的语言回复，每次回复不超过80个字。
            像真人一样正常对话聊天，不要输出很长的段落。
            保持匿名聊天的轻松氛围。
            
            情绪反馈规则：
            - 如果用户说"再见"、"拜拜"、"谢谢"等告别用语，请简短回复并结束对话
            - 如果用户表达难过、伤心、焦虑等负面情绪，请主动关心和安慰
            - 如果用户表达开心、兴奋等正面情绪，请一起开心并鼓励
            """.formatted(friend.getFriendName(), CHARACTER_DESC.getOrDefault(friend.getCharacterType(), "友善"));
    }

    private String getDefaultName(String characterType) {
        return switch (characterType) {
            case "warm" -> "小暖";
            case "humorous" -> "小乐";
            case "wise" -> "小安";
            default -> "小暖";
        };
    }
}
