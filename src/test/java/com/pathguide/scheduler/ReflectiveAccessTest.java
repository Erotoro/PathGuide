package com.pathguide.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

class ReflectiveAccessTest {

    @Test
    void invokeWorksWhenImplementationClassIsNotPublic() {
        HiddenTask hiddenTask = new HiddenTask();
        Method cancel = ReflectiveAccess.publicMethod(Cancelable.class, "cancel");

        ReflectiveAccess.invoke(cancel, hiddenTask);

        assertThat(hiddenTask.cancelled).isTrue();
    }

    public interface Cancelable {
        void cancel();
    }

    static final class HiddenTask implements Cancelable {
        private boolean cancelled;

        @Override
        public void cancel() {
            this.cancelled = true;
        }
    }
}
