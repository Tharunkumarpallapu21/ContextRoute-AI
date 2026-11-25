import logging
from sqlalchemy.orm import Session

from app.models.guest_session import GuestDeviceSession
from app.repositories.offline_sync_repository import OfflineSyncRepository
from app.schemas.hazards import HazardSyncBatchRequest, HazardSyncBatchResponse, HazardSyncItemResult
from app.services.hazard_service import HazardService

logger = logging.getLogger(__name__)

class OfflineSyncService:
    @staticmethod
    def sync_batch(db: Session, session: GuestDeviceSession, payload: HazardSyncBatchRequest) -> HazardSyncBatchResponse:
        results = []
        synced_count = 0

        for r_item in payload.reports:
            try:
                # Process single hazard report submission safely
                resp, _ = HazardService.submit_hazard(db=db, session=session, payload=r_item)
                OfflineSyncRepository.record_sync(
                    db=db,
                    session_id=session.id,
                    entity_type="hazard_report",
                    client_report_id=r_item.client_report_id,
                    server_entity_id=resp.report_id,
                )
                results.append(
                    HazardSyncItemResult(
                        client_report_id=r_item.client_report_id,
                        server_report_id=resp.report_id,
                        status="SYNCED",
                        message="Successfully synchronized",
                    )
                )
                synced_count += 1
            except Exception as err:
                logger.error("Error syncing report %s: %s", r_item.client_report_id, str(err))
                results.append(
                    HazardSyncItemResult(
                        client_report_id=r_item.client_report_id,
                        server_report_id="",
                        status="FAILED",
                        message=f"Sync failed: {str(err)}",
                    )
                )

        return HazardSyncBatchResponse(synced_count=synced_count, results=results)
