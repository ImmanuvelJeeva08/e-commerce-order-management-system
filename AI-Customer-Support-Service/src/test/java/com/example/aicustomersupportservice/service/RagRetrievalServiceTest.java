package com.example.aicustomersupportservice.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "security.jwt.secret=test-only-signing-secret-that-is-long-enough-for-hmac-sha256")
class RagRetrievalServiceTest {

    @Autowired
    private RagRetrievalService ragRetrievalService;

    @Test
    void shouldRetrieveRelevantPolicies() {

        assertPolicyRetrieved(
                "How many days do I have to return an item?",
                "7 calendar days"
        );

        assertPolicyRetrieved(
                "How long does shipping take?",
                "business days"
        );

        assertPolicyRetrieved(
                "When will I receive my refund?",
                "refund"
        );

        assertPolicyRetrieved(
                "Can I cancel an order after it has shipped?",
                "shipped"
        );

        assertPolicyRetrieved(
                "Does every product have a warranty?",
                "warranty"
        );
    }

    private void assertPolicyRetrieved(String question, String expectedText) {

        String result =
                ragRetrievalService.retrieveRelevantPolicies(question);

        System.out.println("\nQuestion: " + question);
        System.out.println("Retrieved context: " + result);

        assertFalse(result.isBlank(),
                "No policy retrieved for: " + question);

        assertTrue(result.toLowerCase().contains(expectedText.toLowerCase()),
                "Expected text '" + expectedText
                        + "' was not found for: " + question);
    }
}