package com.syncscript.collaboration;

import com.syncscript.collaboration.CollaborationDtos.TextOperation;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class OperationalTransformServiceTest {

    private final OperationalTransformService service = new OperationalTransformService();

    @Test
    void transformsInsertAgainstPriorInsert() {
        TextOperation incoming = new TextOperation("insert", 5, "x", 0);
        TextOperation remote = new TextOperation("insert", 2, "abc", 0);

        OperationalTransformService.TransformResult result = service.transform(incoming, List.of(remote));

        Assertions.assertEquals(8, result.operation().index());
        Assertions.assertTrue(result.transformed());
    }

    @Test
    void appliesDelete() {
        TextOperation operation = new TextOperation("delete", 1, "", 3);
        String result = service.apply("abcdef", operation);
        Assertions.assertEquals("aef", result);
    }
}
