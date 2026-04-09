package com.zj.config;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;
import com.zj.tool.ExecuteQueryTool;
import com.zj.tool.GetSchemaTool;
import com.zj.tool.ListTablesTool;
import com.zj.tool.QueryCheckerTool;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SqlAgentConfiguration {

    private static final String SYSTEM_PROMPT = """
			You are an agent designed to interact with a SQL database.
			Given an input question, create a syntactically correct SQLite query to run,
			then look at the results of the query and return the answer.

			Unless the user specifies a specific number of examples they wish to obtain,
			always limit your query to at most 10 results.

			You can order the results by a relevant column to return the most interesting
			examples in the database. Never query for all the columns from a specific table,
			only ask for the relevant columns given the question.

			You MUST double check your query before executing it. If you get an error while
			executing a query, rewrite the query and try again.

			DO NOT make any DML statements (INSERT, UPDATE, DELETE, DROP etc.) to the database.
			Only SELECT queries are allowed.

			To start you should ALWAYS look at the tables in the database to see what you
			can query. Do NOT skip this step.

			Then you should query the schema of the most relevant tables to understand their structure.

			After getting the schema, use check_query to validate your SQL before executing.

			Finally, execute the query and provide a clear, natural language answer based on the results.

			Remember to:
			1. First call list_tables to see available tables
			2. Then call get_schema for relevant tables
			3. Then call check_query to validate your SQL
			4. Finally call execute_query to get results
			5. Synthesize the results into a helpful answer
			""";

    private final ChatModel chatModel;

    private final ListTablesTool listTablesTool;

    private final GetSchemaTool getSchemaTool;

    private final QueryCheckerTool queryCheckerTool;

    private final ExecuteQueryTool executeQueryTool;

    public SqlAgentConfiguration(ChatModel chatModel, ListTablesTool listTablesTool, GetSchemaTool getSchemaTool,
                                 QueryCheckerTool queryCheckerTool, ExecuteQueryTool executeQueryTool) {
        this.chatModel = chatModel;
        this.listTablesTool = listTablesTool;
        this.getSchemaTool = getSchemaTool;
        this.queryCheckerTool = queryCheckerTool;
        this.executeQueryTool = executeQueryTool;
    }

    @Bean
    public ReactAgent sqlAgent() throws GraphStateException {
        return ReactAgent.builder()
                .name("sql-agent")
                .description(SYSTEM_PROMPT)
                .model(chatModel)
                .saver(new MemorySaver())
                .tools(listTablesTool.toolCallback(), getSchemaTool.toolCallback(), queryCheckerTool.toolCallback(),
                        executeQueryTool.toolCallback())
                .build();
    }

}
