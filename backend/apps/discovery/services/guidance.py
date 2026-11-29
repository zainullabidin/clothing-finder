"""Optional colour and skin-tone advisory guidance service (FR-08 / S-12).

Guidance is strictly advisory short text matching advice based only on the
user-selected colour and/or skin-tone options. It never filters search
results, never modifies search criteria, and never imposes priority rules.
"""

from __future__ import annotations

COLOUR_OPTIONS = (
    "Black",
    "White",
    "Navy",
    "Emerald Green",
    "Maroon",
    "Beige / Cream",
    "Pastel Pink",
    "Mustard",
    "Olive",
    "Grey",
)

SKIN_TONE_OPTIONS = (
    "Fair",
    "Light-Medium",
    "Medium / Wheatish",
    "Olive",
    "Deep / Rich",
)

COLOUR_PAIRING_ADVICE: dict[str, str] = {
    "Black": "Pairs cleanly with white, beige, grey, or jewel tones like emerald and maroon.",
    "White": "Pairs easily with navy, black, olive, pastel shades, or earthy neutrals.",
    "Navy": "Pairs well with white, cream, mustard, grey, or soft pastel pink.",
    "Emerald Green": "Pairs well with cream, black, gold-toned neutrals, or soft beige.",
    "Maroon": "Pairs well with beige, cream, black, navy, or muted grey.",
    "Beige / Cream": "Pairs well with olive, maroon, navy, black, or earthy brown tones.",
    "Pastel Pink": "Pairs well with white, grey, navy, or light denim tones.",
    "Mustard": "Pairs well with navy, olive, black, white, or deep maroon.",
    "Olive": "Pairs well with cream, white, black, mustard, or warm beige.",
    "Grey": "Pairs well with black, white, navy, pastel pink, or maroon.",
}

SKIN_TONE_ADVICE: dict[str, str] = {
    "Fair": "Cool blues, navy, emerald green, pastel pink, and crisp white often create balanced contrast.",
    "Light-Medium": "Soft neutrals, olive, navy, maroon, and warm beige generally pair comfortably.",
    "Medium / Wheatish": "Earthy tones like olive, mustard, maroon, emerald green, and cream tend to complement well.",
    "Olive": "Warm neutrals, cream, mustard, maroon, and deep navy typically harmonize well.",
    "Deep / Rich": "Vibrant jewel tones like emerald, mustard, crisp white, maroon, and warm cream stand out cleanly.",
}

ADVISORY_NOTE = (
    "Optional styling advice only. Guidance does not filter search results or change your criteria."
)


def get_guidance_options() -> dict[str, list[str]]:
    return {
        "colour_options": list(COLOUR_OPTIONS),
        "skin_tone_options": list(SKIN_TONE_OPTIONS),
    }


def evaluate_colour_guidance(
    *,
    colour: str | None = None,
    skin_tone: str | None = None,
) -> dict:
    clean_colour = colour.strip() if colour else None
    clean_skin_tone = skin_tone.strip() if skin_tone else None

    advisories: list[dict[str, str]] = []
    if clean_colour:
        advisories.append(
            {
                "kind": "colour",
                "selected": clean_colour,
                "advice": COLOUR_PAIRING_ADVICE[clean_colour],
            }
        )
    if clean_skin_tone:
        advisories.append(
            {
                "kind": "skin_tone",
                "selected": clean_skin_tone,
                "advice": SKIN_TONE_ADVICE[clean_skin_tone],
            }
        )

    summary_text = (
        " ".join(entry["advice"] for entry in advisories) if advisories else None
    )

    return {
        "colour": clean_colour or None,
        "skin_tone": clean_skin_tone or None,
        "has_guidance": bool(advisories),
        "advisory_note": ADVISORY_NOTE,
        "advisories": advisories,
        "summary_text": summary_text,
    }
