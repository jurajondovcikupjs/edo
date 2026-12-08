package sk.upjs.edo;

import java.util.List;

public record RestListResponse<T>(int statusCode, List<T> body) {
}