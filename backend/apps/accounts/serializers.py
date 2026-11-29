from django.contrib.auth import authenticate, get_user_model, password_validation
from rest_framework import serializers


class UserSerializer(serializers.ModelSerializer):
    is_email_verified = serializers.BooleanField(read_only=True)
    google_linked = serializers.SerializerMethodField()

    class Meta:
        model = get_user_model()
        fields = ("id", "email", "is_email_verified", "google_linked")

    def get_google_linked(self, user):
        return hasattr(user, "google_identity")


class RegistrationSerializer(serializers.Serializer):
    email = serializers.EmailField()
    password = serializers.CharField(write_only=True, trim_whitespace=False)

    def validate_email(self, value):
        return get_user_model().objects._canonical_email(value)

    def validate_password(self, value):
        password_validation.validate_password(value)
        return value

    def create(self, validated_data):
        return get_user_model().objects.create_user(**validated_data)


class LoginSerializer(serializers.Serializer):
    email = serializers.EmailField()
    password = serializers.CharField(write_only=True, trim_whitespace=False)

    def validate(self, attrs):
        email = get_user_model().objects._canonical_email(attrs["email"])
        user = authenticate(request=self.context.get("request"), email=email, password=attrs["password"])
        if user is None:
            raise serializers.ValidationError("Invalid email or password.")
        attrs["user"] = user
        return attrs


class EmailSerializer(serializers.Serializer):
    email = serializers.EmailField()


class TokenSerializer(serializers.Serializer):
    token = serializers.CharField(trim_whitespace=False)


class ResetSerializer(TokenSerializer):
    new_password = serializers.CharField(write_only=True, trim_whitespace=False)

    def validate_new_password(self, value):
        password_validation.validate_password(value)
        return value


class RefreshSerializer(serializers.Serializer):
    refresh = serializers.CharField(trim_whitespace=False)


class GoogleTokenSerializer(serializers.Serializer):
    id_token = serializers.CharField(trim_whitespace=False)


class SizeProfileSerializer(serializers.Serializer):
    tops_size = serializers.CharField(
        required=False, allow_blank=True, allow_null=True, max_length=40
    )
    bottoms_size = serializers.CharField(
        required=False, allow_blank=True, allow_null=True, max_length=40
    )
    one_piece_size = serializers.CharField(
        required=False, allow_blank=True, allow_null=True, max_length=40
    )
    updated_at = serializers.DateTimeField(read_only=True)

    def _clean_size(self, value):
        if value is None:
            return None
        cleaned = value.strip()
        return cleaned if cleaned else None

    def validate_tops_size(self, value):
        return self._clean_size(value)

    def validate_bottoms_size(self, value):
        return self._clean_size(value)

    def validate_one_piece_size(self, value):
        return self._clean_size(value)

    def update(self, instance, validated_data):
        for field in ("tops_size", "bottoms_size", "one_piece_size"):
            if field in validated_data:
                setattr(instance, field, validated_data[field])
        instance.save()
        return instance
