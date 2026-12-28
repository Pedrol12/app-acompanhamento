// POST /api/alimentos/cancelar { id }: apaga um alimento salvo. Os registros antigos têm a própria cópia.
import { rotaPost } from "../../_lib/validacao.js";
import { cancelar } from "../../_lib/banco.js";

export const onRequestPost = rotaPost((env, c) => cancelar(env, "alimentos_meus", c.id));
