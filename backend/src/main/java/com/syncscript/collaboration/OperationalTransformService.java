package com.syncscript.collaboration;

import com.syncscript.collaboration.CollaborationDtos.TextOperation;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class OperationalTransformService {

    public record TransformResult(TextOperation operation, boolean transformed) {
    }

    public TransformResult transform(TextOperation incoming, List<TextOperation> concurrentOps) {
        int index = incoming.index();
        boolean transformed = false;

        for (TextOperation remote : concurrentOps) {
            if ("insert".equals(remote.type())) {
                int len = remote.text() == null ? 0 : remote.text().length();
                if (remote.index() <= index) {
                    index += len;
                    transformed = true;
                }
            } else if ("delete".equals(remote.type())) {
                int len = remote.length();
                if (remote.index() < index) {
                    index -= Math.min(len, index - remote.index());
                    transformed = true;
                }
            }
        }

        return new TransformResult(new TextOperation(incoming.type(), Math.max(0, index), incoming.text(), incoming.length()), transformed);
    }

    public String apply(String currentText, TextOperation operation) {
        String safe = currentText == null ? "" : currentText;
        if ("insert".equals(operation.type())) {
            int idx = Math.min(Math.max(0, operation.index()), safe.length());
            String text = operation.text() == null ? "" : operation.text();
            return safe.substring(0, idx) + text + safe.substring(idx);
        }
        if ("delete".equals(operation.type())) {
            int idx = Math.min(Math.max(0, operation.index()), safe.length());
            int len = Math.max(0, operation.length());
            int end = Math.min(safe.length(), idx + len);
            return safe.substring(0, idx) + safe.substring(end);
        }
        throw new IllegalArgumentException("Unsupported operation type: " + operation.type());
    }
}
