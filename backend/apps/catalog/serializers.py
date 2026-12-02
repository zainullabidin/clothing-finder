from urllib.parse import quote_plus, urlsplit

from django.conf import settings
from rest_framework import serializers

from .models import Listing, PurchaseRoute


FIXTURE_SOURCE_DOMAIN = "fixture.clothingfinder.invalid"


class PurchaseRouteSerializer(serializers.ModelSerializer):
    external_maps_url = serializers.SerializerMethodField()

    class Meta:
        model = PurchaseRoute
        fields = ("kind", "label", "url", "location_text", "external_maps_url")

    def get_external_maps_url(self, route):
        if route.kind == PurchaseRoute.Kind.STORE and route.location_text:
            return "https://www.google.com/maps/search/?api=1&query=" + quote_plus(
                route.location_text
            )
        return None


class ListingSerializer(serializers.ModelSerializer):
    source = serializers.SerializerMethodField()
    price = serializers.SerializerMethodField()
    stock = serializers.SerializerMethodField()
    purchase_routes = serializers.SerializerMethodField()
    missing_fields = serializers.SerializerMethodField()

    class Meta:
        model = Listing
        fields = (
            "id", "name", "image_url", "price", "source", "stock",
            "purchase_routes", "missing_fields", "has_conflicts",
        )

    def get_source(self, listing):
        return {"name": listing.source.name, "domain": listing.source.domain}

    def get_price(self, listing):
        if listing.price_amount is None or not listing.currency:
            return None
        return {"amount": f"{listing.price_amount:.2f}", "currency": listing.currency}

    def get_stock(self, listing):
        display = dict(Listing.StockStatus.choices)[listing.stock_status]
        return {"status": listing.stock_status, "display": display}

    def get_purchase_routes(self, listing):
        if (
            listing.source.domain == FIXTURE_SOURCE_DOMAIN
            and not getattr(settings, "DEMO_FIXTURES_ENABLED", False)
        ):
            return []
        routes = listing.purchase_routes.filter(is_usable=True)
        return PurchaseRouteSerializer(routes, many=True).data

    def to_representation(self, instance):
        data = super().to_representation(instance)
        request = self.context.get("request")
        image_url = data.get("image_url") or ""
        if request is not None and "/api/v1/fixture-images/" in image_url:
            parsed = urlsplit(image_url)
            data["image_url"] = request.build_absolute_uri(parsed.path)
        return data

    def get_missing_fields(self, listing):
        fields = ("name", "description", "price_amount", "currency")
        return [field for field in fields if not getattr(listing, field)]


class ListingDetailSerializer(ListingSerializer):
    last_updated_date = serializers.SerializerMethodField()
    source_check = serializers.SerializerMethodField()
    available_sizes = serializers.SerializerMethodField()
    available_sizes_display = serializers.SerializerMethodField()

    class Meta(ListingSerializer.Meta):
        fields = ListingSerializer.Meta.fields + (
            "description",
            "last_updated_date",
            "source_check",
            "available_sizes",
            "available_sizes_display",
        )

    def get_last_updated_date(self, listing):
        if not listing.retailer_updated_at:
            return None
        return listing.retailer_updated_at.strftime("%d %b %Y")

    def get_source_check(self, listing):
        value = listing.last_successful_source_check_at
        return {"last_successful_source_check_at": value.isoformat() if value else None}

    def get_available_sizes(self, listing):
        sizes = []
        seen = set()
        for fact in listing.facts.all():
            if fact.field_name.strip().lower() not in ("size", "sizes", "available_sizes"):
                continue
            raw = fact.value
            candidates = raw if isinstance(raw, list) else [raw]
            for entry in candidates:
                if entry in (None, ""):
                    continue
                text = str(entry).strip()
                if text and text not in seen:
                    seen.add(text)
                    sizes.append(text)
        return sizes

    def get_available_sizes_display(self, listing):
        sizes = self.get_available_sizes(listing)
        return ", ".join(sizes) if sizes else "Unavailable"


class ComparisonRequestSerializer(serializers.Serializer):
    listing_ids = serializers.ListField(
        child=serializers.UUIDField(),
        required=True,
        allow_empty=True,
        max_length=3,
    )

    def validate_listing_ids(self, value):
        deduped = list(dict.fromkeys(value))
        if len(deduped) > 3:
            raise serializers.ValidationError("At most 3 clothing items can be compared at once.")
        return deduped


class ListingReportCreateSerializer(serializers.Serializer):
    """Validates user-submitted inaccurate-listing report details (FR-15 / S-16)."""

    details = serializers.CharField(
        required=True,
        allow_blank=False,
        trim_whitespace=True,
        max_length=2000,
    )
