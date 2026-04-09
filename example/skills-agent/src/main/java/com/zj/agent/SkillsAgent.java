package com.zj.agent;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.extension.tools.filesystem.ListFilesTool;
import com.alibaba.cloud.ai.graph.agent.extension.tools.filesystem.ReadFileTool;
import com.alibaba.cloud.ai.graph.agent.extension.tools.filesystem.WriteFileTool;
import com.alibaba.cloud.ai.graph.agent.hook.shelltool.ShellToolAgentHook;
import com.alibaba.cloud.ai.graph.agent.hook.skills.SkillsAgentHook;
import com.alibaba.cloud.ai.graph.agent.tools.ShellTool;
import com.alibaba.cloud.ai.graph.agent.tools.ShellTool2;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.skills.registry.SkillRegistry;
import com.alibaba.cloud.ai.graph.skills.registry.classpath.ClasspathSkillRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class SkillsAgent {

    private static final Logger logger = LoggerFactory.getLogger(SkillsAgent.class);

    public ReactAgent buildAgent(ChatModel chatModel) {

//        SkillRegistry registry = FileSystemSkillRegistry.builder()
//                .projectSkillsDirectory(System.getProperty("user.dir") + "/skills")
//                .build();

        SkillRegistry registry = ClasspathSkillRegistry.builder()
                .classpathPath("skills")
                .build();

        SkillsAgentHook hook = SkillsAgentHook.builder()
                .skillRegistry(registry)
                .build();


        List<ToolCallback> tools = new ArrayList<>();
        tools.add(ReadFileTool.createReadFileToolCallback(ReadFileTool.DESCRIPTION));
        tools.add(WriteFileTool.createWriteFileToolCallback(WriteFileTool.DESCRIPTION));
        tools.add(ListFilesTool.createListFilesToolCallback(ListFilesTool.DESCRIPTION));
        tools.add( ShellTool.builder(System.getProperty("user.dir"))
                .build());
        ShellToolAgentHook shellHook = ShellToolAgentHook.builder()
                .shellToolName("shell")
                .build();


        return ReactAgent.builder()
                .name("skills-agent")
                .model(chatModel)
                .saver(new MemorySaver())
                .tools(tools)
                .hooks(List.of(hook, shellHook))
                .build();
    }
}
