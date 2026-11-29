import uuid

from django.conf import settings
from django.db import models


class RetailerSource(models.Model):
    class AccessStatus(models.TextChoices):
        CANDIDATE = "CANDIDATE", "Candidate"
        APPROVED = "APPROVED", "Approved"
        BLOCKED = "BLOCKED", "Blocked"
        UNSUPPORTED = "UNSUPPORTED", "Unsupported"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    name = models.CharField(max_length=200)
    domain = models.CharField(max_length=253, unique=True)
    access_status = models.CharField(
        max_length=16,
        choices=AccessStatus.choices,
        default=AccessStatus.CANDIDATE,
    )
    extraction_enabled = models.BooleanField(default=False)
    approval_reference = models.CharField(max_length=200, blank=True)
    assessed_at = models.DateTimeField(null=True, blank=True)
    limitations = models.TextField(blank=True)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        ordering = ("name", "domain")

    def __str__(self):
        return self.name


class Listing(models.Model):
    class StockStatus(models.TextChoices):
        UNKNOWN = "UNKNOWN", "NA"
        IN_STOCK = "IN_STOCK", "In Stock"
        OUT_OF_STOCK = "OUT_OF_STOCK", "Out of Stock"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    source = models.ForeignKey(
        RetailerSource,
        on_delete=models.PROTECT,
        related_name="listings",
    )
    canonical_url = models.URLField(max_length=2048)
    name = models.CharField(max_length=500, null=True, blank=True)
    description = models.TextField(null=True, blank=True)
    image_url = models.URLField(max_length=2048)
    price_amount = models.DecimalField(
        max_digits=12,
        decimal_places=2,
        null=True,
        blank=True,
    )
    currency = models.CharField(max_length=3, null=True, blank=True)
    stock_status = models.CharField(
        max_length=16,
        choices=StockStatus.choices,
        default=StockStatus.UNKNOWN,
    )
    retailer_updated_at = models.DateTimeField(null=True, blank=True)
    last_successful_source_check_at = models.DateTimeField(null=True, blank=True)
    has_conflicts = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        ordering = ("-updated_at", "id")
        constraints = [
            models.UniqueConstraint(
                fields=("source", "canonical_url"),
                name="catalog_listing_source_url_unique",
            ),
            models.CheckConstraint(
                condition=(
                    models.Q(price_amount__isnull=True, currency__isnull=True)
                    | models.Q(price_amount__isnull=False, currency__isnull=False)
                ),
                name="catalog_listing_price_currency_together",
            ),
        ]
        indexes = [
            models.Index(fields=("source", "stock_status")),
            models.Index(fields=("last_successful_source_check_at",)),
        ]


class PurchaseRoute(models.Model):
    class Kind(models.TextChoices):
        ONLINE = "ONLINE", "Online"
        STORE = "STORE", "Store"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    listing = models.ForeignKey(
        Listing,
        on_delete=models.CASCADE,
        related_name="purchase_routes",
    )
    kind = models.CharField(max_length=8, choices=Kind.choices)
    url = models.URLField(max_length=2048, null=True, blank=True)
    location_text = models.CharField(max_length=500, null=True, blank=True)
    label = models.CharField(max_length=250, blank=True)
    is_usable = models.BooleanField(default=True)
    source_url = models.URLField(max_length=2048, null=True, blank=True)

    class Meta:
        constraints = [
            models.CheckConstraint(
                condition=(
                    models.Q(kind="ONLINE", url__isnull=False)
                    | models.Q(kind="STORE", location_text__isnull=False)
                ),
                name="catalog_route_required_destination",
            ),
        ]


class ListingFact(models.Model):
    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    listing = models.ForeignKey(
        Listing,
        on_delete=models.CASCADE,
        related_name="facts",
    )
    field_name = models.CharField(max_length=80)
    value = models.JSONField()
    source_url = models.URLField(max_length=2048)
    extraction_method = models.CharField(max_length=40)
    observed_at = models.DateTimeField(auto_now_add=True)
    is_conflicting = models.BooleanField(default=False)

    class Meta:
        indexes = [models.Index(fields=("listing", "field_name"))]


class SourceCheckAttempt(models.Model):
    class Outcome(models.TextChoices):
        STARTED = "STARTED", "Started"
        SUCCEEDED = "SUCCEEDED", "Succeeded"
        FAILED = "FAILED", "Failed"
        BLOCKED = "BLOCKED", "Blocked"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    source = models.ForeignKey(
        RetailerSource,
        on_delete=models.PROTECT,
        related_name="check_attempts",
    )
    listing = models.ForeignKey(
        Listing,
        on_delete=models.SET_NULL,
        related_name="source_check_attempts",
        null=True,
        blank=True,
    )
    started_at = models.DateTimeField()
    completed_at = models.DateTimeField(null=True, blank=True)
    outcome = models.CharField(
        max_length=16,
        choices=Outcome.choices,
        default=Outcome.STARTED,
    )
    failure_category = models.CharField(max_length=80, blank=True)
    http_status = models.PositiveSmallIntegerField(null=True, blank=True)

    class Meta:
        ordering = ("-started_at",)
        indexes = [models.Index(fields=("source", "started_at"))]


class ListingReport(models.Model):
    """Persistent user-submitted inaccuracy report for an eligible clothing listing (FR-15 / S-16)."""

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    listing = models.ForeignKey(
        Listing,
        on_delete=models.CASCADE,
        related_name="reports",
    )
    reporter = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.CASCADE,
        related_name="listing_reports",
    )
    details = models.TextField()
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        ordering = ("-created_at", "id")
        indexes = [
            models.Index(fields=("listing", "created_at")),
            models.Index(fields=("reporter", "created_at")),
        ]

    def __str__(self):
        return f"Report {self.id} for {self.listing_id}"
