package com.tripsync.invitation.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class InvitationEmailService {
    private static final Logger log = LoggerFactory.getLogger(InvitationEmailService.class);

    private final RestClient restClient=RestClient.create();

    // Optional: when empty the invitation link is only logged (handy for local development)
    @Value("${RESEND_API_KEY:}")
    private String resendApiKey;

    @Value("${RESEND_FROM_EMAIL:onboarding@resend.dev}")
    private String fromEmail;

    @Value("${app.invitation.base-url}")
    private String baseUrl;

    public void sendInvitation(String inviteeEmail,String tripTitle,String rawToken,int expirationHours){

        String invitationUrl = baseUrl + "/invitations/accept?token=" + rawToken;

        if (resendApiKey == null || resendApiKey.isBlank()){
            log.warn("RESEND_API_KEY is not set - email NOT sent. Invitation link for {}: {}",
                    inviteeEmail, invitationUrl);
            return;
        }

        String emailBody =
                "You have been invited to join the trip: "
                        + tripTitle + "\n\n"
                        + "Open the following link to review and accept "
                        + "the invitation:\n"
                        + invitationUrl + "\n\n"
                        + "This invitation expires after " + expirationHours + " hours.\n\n"
                        + "If you were not expecting this invitation, "
                        + "you can ignore this email.";

        Map<String,Object> requestBody = Map.of(
                "from",fromEmail,
                "to", List.of(inviteeEmail),
                "subject","TripSync - Trip Invitation",
                "text",emailBody
        );
        try{
            restClient.post()
                    .uri("https://api.resend.com/emails")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization","Bearer "+resendApiKey)
                    .body(requestBody)
                    .retrieve()
                    .toBodilessEntity();
        }catch (RestClientException ex){
            log.error("Failed to send invitation email", ex);
            // throwing rolls back the invitation so the owner can simply retry
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not send the invitation email. Please try again later.");
        }
    }
}
