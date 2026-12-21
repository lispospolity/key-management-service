package app.dto;

import app.dto.response.Response;
import app.key.KeyService.KeyServiceError;


public record Result(
        KeyServiceError error,
        Response response
) {}