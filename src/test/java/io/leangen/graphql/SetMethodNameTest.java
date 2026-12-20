package io.leangen.graphql;

import graphql.ExecutionResult;
import graphql.GraphQL;
import graphql.schema.GraphQLSchema;
import io.leangen.graphql.annotations.GraphQLArgument;
import io.leangen.graphql.annotations.GraphQLMutation;
import io.leangen.graphql.annotations.GraphQLQuery;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SetMethodNameTest {

    public static class Payload {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Payload set(String value) {
            this.name = value;
            return this;
        }
    }

    public static class Api {
        @GraphQLQuery(name = "ping")
        public String ping() {
            return "pong";
        }

        @GraphQLMutation(name = "save")
        public String save(@GraphQLArgument(name = "payload") Payload payload) {
            return payload.getName();
        }
    }

    @Test
    public void oneArgumentSetMethodIsNotTreatedAsJavaBeanSetter() {
        GraphQLSchema schema = new GraphQLSchemaGenerator()
                .withOperationsFromSingleton(new Api())
                .generate();
        ExecutionResult result = GraphQL.newGraphQL(schema).build()
                .execute("mutation { save(payload: { name: \"hello\" }) }");

        assertTrue(result.getErrors().toString(), result.getErrors().isEmpty());
        assertEquals("hello", ((Map<?, ?>) result.getData()).get("save"));
    }
}
