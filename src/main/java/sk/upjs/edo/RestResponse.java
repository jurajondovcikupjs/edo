package sk.upjs.edo;

public record RestResponse<T>(int statusCode, T body) {
}