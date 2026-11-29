from dataclasses import dataclass, field
from decimal import Decimal, InvalidOperation


EXCLUDED_TERMS = {
    "shoe", "shoes", "sneaker", "sneakers", "sandal", "sandals",
    "handbag", "handbags", "bag", "bags", "belt", "belts",
    "jewelry", "jewellery", "watch", "watches", "accessory", "accessories",
}


@dataclass(frozen=True)
class NormalizedProduct:
    name: str | None
    image_url: str
    purchase_url: str | None
    store_location: str | None
    price_amount: Decimal | None
    currency: str | None
    stock_status: str
    has_conflicts: bool = False
    facts: list = field(default_factory=list)


def _value(candidate, key, default=None):
    value = candidate.get(key, default)
    return getattr(value, "value", value)


def normalize_product(candidate):
    name = _value(candidate, "name")
    category = _value(candidate, "category", "") or ""
    scope_text = f"{name or ''} {category}".lower().replace("/", " ")
    words = set(scope_text.replace("-", " ").split())
    if words & EXCLUDED_TERMS:
        return None
    image_url = _value(candidate, "image_url")
    purchase_url = _value(candidate, "purchase_url")
    store_location = _value(candidate, "store_location")
    if not image_url or not (purchase_url or store_location):
        return None

    raw_price = _value(candidate, "price_amount")
    currency = _value(candidate, "currency")
    try:
        price = Decimal(str(raw_price)) if raw_price not in (None, "") else None
    except InvalidOperation:
        price = None
    currency = str(currency).upper() if price is not None and currency else None
    if not currency:
        price = None

    observations = candidate.get("price_observations", [])
    distinct = {(str(item.get("value")), item.get("currency")) for item in observations}
    return NormalizedProduct(
        name=name,
        image_url=image_url,
        purchase_url=purchase_url,
        store_location=store_location,
        price_amount=price,
        currency=currency,
        stock_status=_value(candidate, "stock_status", "UNKNOWN") or "UNKNOWN",
        has_conflicts=len(distinct) > 1,
        facts=list(observations),
    )
