from django.contrib import admin

from .models import Listing, ListingFact, ListingReport, PurchaseRoute, RetailerSource, SourceCheckAttempt


@admin.register(ListingReport)
class ListingReportAdmin(admin.ModelAdmin):
    list_display = ("id", "listing", "reporter", "short_details", "created_at")
    list_filter = ("created_at",)
    search_fields = ("listing__name", "listing__canonical_url", "reporter__email", "details")
    readonly_fields = ("id", "listing", "reporter", "details", "created_at")

    @admin.display(description="Report Details")
    def short_details(self, obj):
        text = (obj.details or "").strip()
        return text if len(text) <= 80 else f"{text[:77]}..."


admin.site.register(RetailerSource)
admin.site.register(Listing)
admin.site.register(PurchaseRoute)
admin.site.register(ListingFact)
admin.site.register(SourceCheckAttempt)
