"""Built-in Form Toolkit endpoints: Photo/Signature Presets and Age Calculator."""

from __future__ import annotations

from fastapi import APIRouter, HTTPException

from app.models.schemas import AgeCheckRequest, AgeCheckResponse, PhotoPreset
from app.services.age_calculator import evaluate_age_eligibility

router = APIRouter(prefix="/api/v1/tools", tags=["Toolkit"])

EXAM_PHOTO_PRESETS: list[PhotoPreset] = [
    PhotoPreset(
        id="ssc_photo",
        exam_name="SSC (CGL / CHSL / MTS / GD)",
        doc_type="photo",
        min_kb=20,
        max_kb=50,
        width_px=275,
        height_px=354,
        dpi=200,
        notes="3.5 cm x 4.5 cm JPEG, light background, face clearly visible without cap/spectacles.",
    ),
    PhotoPreset(
        id="ssc_signature",
        exam_name="SSC (CGL / CHSL / MTS / GD)",
        doc_type="signature",
        min_kb=10,
        max_kb=20,
        width_px=315,
        height_px=157,
        dpi=200,
        notes="4.0 cm x 2.0 cm JPEG, black or blue ink on clean white paper.",
    ),
    PhotoPreset(
        id="rrb_photo",
        exam_name="Railway RRB (ALP / NTPC / Group D)",
        doc_type="photo",
        min_kb=30,
        max_kb=70,
        width_px=320,
        height_px=240,
        dpi=200,
        notes="Recent colour passport photo against plain white background.",
    ),
    PhotoPreset(
        id="rrb_signature",
        exam_name="Railway RRB (ALP / NTPC / Group D)",
        doc_type="signature",
        min_kb=30,
        max_kb=70,
        width_px=315,
        height_px=157,
        dpi=200,
        notes="Running handwriting (not block letters) on white paper.",
    ),
    PhotoPreset(
        id="upsc_photo",
        exam_name="UPSC (CSE / NDA / CDS)",
        doc_type="photo",
        min_kb=20,
        max_kb=300,
        width_px=350,
        height_px=350,
        dpi=200,
        notes="Square 350x350 to 1000x1000 px, JPG format, 3/4th face coverage.",
    ),
    PhotoPreset(
        id="upsc_signature",
        exam_name="UPSC (CSE / NDA / CDS)",
        doc_type="signature",
        min_kb=20,
        max_kb=300,
        width_px=350,
        height_px=150,
        dpi=200,
        notes="Clean black ink signature on white sheet.",
    ),
    PhotoPreset(
        id="ibps_photo",
        exam_name="IBPS (PO / Clerk / RRB)",
        doc_type="photo",
        min_kb=20,
        max_kb=50,
        width_px=200,
        height_px=230,
        dpi=200,
        notes="4.5 cm x 3.5 cm, 200x230 pixels preferred.",
    ),
    PhotoPreset(
        id="ibps_signature",
        exam_name="IBPS (PO / Clerk / RRB)",
        doc_type="signature",
        min_kb=10,
        max_kb=20,
        width_px=140,
        height_px=60,
        dpi=200,
        notes="140x60 pixels preferred, avoid capital letters.",
    ),
]


@router.get("/photo-presets", response_model=list[PhotoPreset])
def get_photo_presets() -> list[PhotoPreset]:
    return EXAM_PHOTO_PRESETS


@router.post("/age-check", response_model=AgeCheckResponse)
def check_age(payload: AgeCheckRequest) -> AgeCheckResponse:
    try:
        return evaluate_age_eligibility(
            dob=payload.date_of_birth,
            cutoff_date=payload.cutoff_date,
            min_age=payload.min_age,
            max_age=payload.max_age,
        )
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
