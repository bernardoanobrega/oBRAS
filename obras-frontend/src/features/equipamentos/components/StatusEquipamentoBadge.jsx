import Badge from "../../../shared/components/ui/Badge.jsx";
import { rotuloStatus, tomDoStatus } from "../utils/equipamentos.js";

export default function StatusEquipamentoBadge({ status }) {
  return <Badge tom={tomDoStatus(status)}>{rotuloStatus(status)}</Badge>;
}
