
package com.krikbuzz.service;

import org.springframework.stereotype.Service;
import java.util.Locale;

@Service
public class ChatModerationService {

    private static final String[] BLOCKED_WORDS = {
        "abuseword1",
        "abuseword2",
        "threat",
        "stupid",
        "useless"
    };

    public boolean isAllowed(String message) {

        if (message == null || message.isBlank()) {
            return false;
        }

        String text = message.toLowerCase(Locale.ROOT);

        for (String word : BLOCKED_WORDS) {
            if (text.contains(word)) {
                return false;
            }
        }

        return true;
    }
}
