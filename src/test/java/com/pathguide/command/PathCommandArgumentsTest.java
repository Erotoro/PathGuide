package com.pathguide.command;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PathCommandArgumentsTest {

    @Test
    void joinRangeKeepsSpacesInsideLandmarkNameBeforeVisibilityArgument() {
        String[] args = {"privacy", "my", "home", "private"};

        String result = PathCommandArguments.joinRange(args, 1, args.length - 1);

        assertThat(result).isEqualTo("my home");
    }

    @Test
    void joinRangeCanStillReturnSingleWordArgument() {
        String[] args = {"privacy", "market", "public"};

        String result = PathCommandArguments.joinRange(args, 1, args.length - 1);

        assertThat(result).isEqualTo("market");
    }
}
