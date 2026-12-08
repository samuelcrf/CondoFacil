import {
  classeDoSeloDeStatus,
  rotuloDoStatus,
} from "../utilitarios/rotulosDeStatusEPrioridade.js";

export default function SeloDeStatus({ status }) {
  return (
    <span className={`badge ${classeDoSeloDeStatus(status)}`}>
      {rotuloDoStatus(status)}
    </span>
  );
}
