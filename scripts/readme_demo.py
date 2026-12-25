import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from subprocess import check_output


BASE = "http://10.0.2.2:18761"
QUIZ_ID = "12628a12-9b9b-3f35-a3cf-5111b513e5b5"
PLANTS = [
    ("6LPZR", "Liverleaf", "Hepatica nobilis Schreb.", "Christel Muri", "66625e15d413c1964c195c427bee82c697e9ceb4"),
    ("4MDK3", "Cowslip", "Primula veris L.", "Lucie Ernoult", "b55c0f92e0339362e2fa4e53f7b1176639dea37b"),
    ("69GPL", "Cornflower", "Centaurea cyanus L.", "Graziano", "42fe0a676a4b1c858767278de19241283dd943b6"),
    ("QBVH", "Bluebell", "Campanula rotundifolia L.", "Christian Henkel", "3d91ba561e0d5bd05ff65988da761661f3143024"),
]


def fixtures():
    quiz = dict(id=QUIZ_ID, type="EDITORIAL", name="Meadow flowers", visibility="GLOBAL",
                createdAt="2026-01-01T12:00:00", updatedAt="2026-01-01T12:00:00",
                author="438bc830-df5e-3c75-baad-be64b1f08d1e", authorName=None, assignedTo=None)
    feed, detail, game = [], [], []
    responses = {}
    for index, (key, common, scientific, author, photo) in enumerate(PLANTS, 1):
        path = f"/images/{key}.jpg"
        responses[path] = check_output(["curl", "-fsSL", "--max-time", "25", "--retry", "2",
                                        f"https://bs.plantnet.org/image/o/{photo}"])
        if not responses[path].startswith(b"\xff\xd8"):
            raise ValueError(f"Expected a JPEG for {common}")
        image = dict(url=BASE + path, attributionText=f"{author} — CC_BY_SA",
                     licenseType="CC_BY_SA", rightsHolder=author)
        date = ("2024-02-18", "2019-04-10", "2023-06-14", "2019-05-30")[index - 1]
        observation = dict(id=index, image=image, eventDate=date)
        names = dict(scientificName=scientific, vernacularName=common)
        feed.append(dict(taxonId=key, observationIds=[], taxon=dict(id=key, classification={}, **names),
                         preview=dict(type="STILL_IMAGE", allowsReuse=True, **image)))
        detail.append(dict(taxonId=key, observationsStatus="READY", observations=[observation], **names))
        game.append(dict(taxonId=key, photos=[observation]))
    route = f"/api/v1/quizzes/{QUIZ_ID}"
    responses["/api/v1/feed"] = dict(page=0, size=20, totalPages=1, totalElements=1,
                                     items=[dict(type="QUIZ", quiz=dict(species=feed, **quiz))])
    responses[route + "/detail"] = dict(species=detail, **quiz)
    responses[route + "/game-photos"] = dict(species=game)
    responses["/actuator/health"] = {"status": "UP"}
    responses["/api/v1/observations/random-images"] = []
    return responses


def server():
    responses = fixtures()

    class Handler(BaseHTTPRequestHandler):
        def do_GET(self):
            data = responses.get(self.path.partition("?")[0])
            if data is None:
                self.send_error(404)
                return
            picture = isinstance(data, bytes)
            body = data if picture else json.dumps(data).encode()
            self.send_response(200)
            self.send_header("Content-Type", "image/jpeg" if picture else "application/json")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        do_POST = do_GET

    return ThreadingHTTPServer(("127.0.0.1", 18761), Handler)


if __name__ == "__main__":
    server().serve_forever()
