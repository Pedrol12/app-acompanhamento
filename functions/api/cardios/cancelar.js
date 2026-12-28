// POST /api/cardios/cancelar { id }: marca como cancelado (nada se apaga).
import { rotaPost } from "../../_lib/validacao.js";
import { cancelar } from "../../_lib/banco.js";

export const onRequestPost = rotaPost((env, c) => cancelar(env, "cardios", c.id));
