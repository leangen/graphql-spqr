package io.leangen.graphql;

import graphql.schema.GraphQLEnumType;
import graphql.schema.GraphQLInterfaceType;
import graphql.schema.GraphQLSchema;
import io.leangen.graphql.annotations.GraphQLArgument;
import io.leangen.graphql.annotations.GraphQLQuery;
import io.leangen.graphql.annotations.types.GraphQLInterface;
import io.leangen.graphql.generator.mapping.strategy.DefaultImplementationDiscoveryStrategy;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests whether auto-discovered interface implementation types are correctly registered in the schema
 */
public class ImplementationAutoDiscoveryTest {

    @Test
    public void hiddenTypesTest() {
        GraphQLSchema schema = schemaFor(new ManualService());
        assertNull(schema.getType("One"));
        assertNull(schema.getType("Two"));
    }

    @Test
    public void explicitAdditionalTypesTest() {
        GraphQLSchema schema = new TestSchemaGenerator()
                .withOperationsFromSingleton(new ContainerService())
                .withImplementationDiscoveryStrategy(new DefaultImplementationDiscoveryStrategy()
                        .withAdditionalImplementations(MultiContainer.class))
                .generate();
        assertEquals(1, schema.getAdditionalTypes().size());
        assertNotNull(schema.getType("MultiContainer_String"));
    }

    @Test
    public void explicitTypesTest() {
        GraphQLSchema schema = schemaFor(new ManualExplicitService());
        assertNotNull(schema.getType("One"));
        assertNotNull(schema.getType("Two"));
    }

    @Test
    public void discoveredTypesTest() {
        GraphQLSchema schema = schemaFor(new AutoService());
        assertNotNull(schema.getType("One"));
        assertNotNull(schema.getType("Two"));
    }

    @Test
    public void discoveredExplicitTypesTest() {
        GraphQLSchema schema = schemaFor(new AutoExplicitService());
        assertNotNull(schema.getType("One"));
        assertNotNull(schema.getType("Two"));
    }

    @Test
    public void enumInterfaceImplementationDoesNotLeaveUnresolvedTypeReferenceTest() {
        GraphQLSchema schema = new TestSchemaGenerator()
                .withOperationsFromSingleton(new EnumImplementationService())
                .withImplementationDiscoveryStrategy(new DefaultImplementationDiscoveryStrategy()
                        .withAdditionalImplementations(EnumImplementation.class, ObjectImplementation.class))
                .generate();

        GraphQLInterfaceType interfaceType = (GraphQLInterfaceType) schema.getType("EnumImplemented");
        assertEquals(1, schema.getImplementations(interfaceType).size());
        assertEquals("ObjectImplementation", schema.getImplementations(interfaceType).get(0).getName());
        assertTrue(schema.getType("EnumImplementation") instanceof GraphQLEnumType);
    }

    private GraphQLSchema schemaFor(Object service) {
        return new TestSchemaGenerator()
                .withOperationsFromSingleton(service)
                .generate();
    }

    @GraphQLInterface(name = "Manual")
    interface Manual {
        @GraphQLQuery String makeSchemaValidationPass = "";
    }

    @GraphQLInterface(name = "Auto", implementationAutoDiscovery = true)
    interface Auto {
        @GraphQLQuery String makeSchemaValidationPass = "";
    }

    public static class One implements Manual, Auto {
        public String getOne() {
            return "one";
        }
    }

    public static class Two implements Manual, Auto {
        public String getTwo() {
            return "two";
        }
    }

    public static class ManualService {
        @GraphQLQuery(name = "find")
        public Manual findFlat(@GraphQLArgument(name = "one") boolean one) {
            return one ? new One() : new Two();
        }
    }

    public static class ManualExplicitService extends ManualService {
        @GraphQLQuery(name = "one")
        public One findOne() {
            return new One();
        }

        @GraphQLQuery(name = "two")
        public Two findTwo() {
            return new Two();
        }
    }

    public static class AutoService {
        @GraphQLQuery(name = "find")
        public Auto findDeep(@GraphQLArgument(name = "one") boolean one) {
            return one ? new One() : new Two();
        }
    }

    public static class AutoExplicitService extends AutoService {
        @GraphQLQuery(name = "one")
        public One findOne() {
            return new One();
        }

        @GraphQLQuery(name = "two")
        public Two findTwo() {
            return new Two();
        }
    }

    @GraphQLInterface(name = "EnumImplemented")
    public interface EnumImplemented {
        String getName();
    }

    public enum EnumImplementation implements EnumImplemented {
        INSTANCE;

        @Override
        public String getName() {
            return name();
        }
    }

    public static class ObjectImplementation implements EnumImplemented {

        @Override
        public String getName() {
            return "object";
        }

        public EnumImplementation getEnumImplementation() {
            return EnumImplementation.INSTANCE;
        }
    }

    public static class EnumImplementationService {

        @GraphQLQuery
        public EnumImplemented find() {
            return new ObjectImplementation();
        }
    }

    @GraphQLInterface(name = "Container")
    public interface Container<T> {
        T getItem();
    }

    public static class MultiContainer<T> implements Container<List<T>> {
        @Override
        public List<T> getItem() {
            return null;
        }
    }

    public static class ContainerService {
        @GraphQLQuery
        public Container<List<String>> strings() {
            return null;
        }
    }
}
