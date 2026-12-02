package com.srms.feedback.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ComplaintResponseForm {

    @NotBlank(message = "Write a response for the guest.")
    @Size(max = 1000, message = "The response can be up to 1000 characters.")
    private String response;

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }
}
