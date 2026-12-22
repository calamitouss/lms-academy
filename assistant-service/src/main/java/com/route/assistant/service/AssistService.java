package com.route.assistant.service;

import com.route.assistant.api.AssistRequest;
import com.route.assistant.api.AssistRequest.FeedbackDraft;
import com.route.assistant.api.AssistRequest.LessonQuestion;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Turns a request into a prompt and sends it to the AI model. The rules for the AI are in resources/prompts. */
@Service
public class AssistService {

    private final ChatClient chatClient;
    private final String lessonRules;
    private final String feedbackRules;

    public AssistService(ChatClient.Builder builder,
                         @Value("classpath:prompts/lesson-question.txt") Resource lessonRules,
                         @Value("classpath:prompts/feedback-draft.txt") Resource feedbackRules) throws IOException {
        this.chatClient = builder.build();
        this.lessonRules = lessonRules.getContentAsString(StandardCharsets.UTF_8);
        this.feedbackRules = feedbackRules.getContentAsString(StandardCharsets.UTF_8);
    }

    public String handle(AssistRequest request) {
        return switch (request) {
            case LessonQuestion q -> ask(lessonRules, """
                    <lesson title="%s">
                    %s
                    </lesson>
                    <question>
                    %s
                    </question>""".formatted(q.lessonTitle(), q.lessonContent(), q.question()));
            case FeedbackDraft f -> ask(feedbackRules, """
                    <assignment maxScore="%d">
                    %s
                    </assignment>
                    <submission>
                    %s
                    </submission>""".formatted(f.maxScore(), f.assignmentDescription(), f.submission()));
        };
    }

    private String ask(String rules, String input) {
        return chatClient.prompt()
                .messages(new SystemMessage(rules), new UserMessage(input))
                .call()
                .content();
    }
}
