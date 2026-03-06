from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from contextlib import asynccontextmanager

from app.api.detection import router as detection_router
from app.api.training import router as training_router
from app.core.config import API_HOST, API_PORT


@asynccontextmanager
async def lifespan(app: FastAPI):
    print("Starting Road Damage Detection AI Service...")
    print(f"API will be available at http://{API_HOST}:{API_PORT}")
    yield
    print("Shutting down AI Service...")


app = FastAPI(
    title="Road Damage Detection AI Service",
    description="基于YOLO8的道路路面病害智能检测API服务",
    version="1.0.0",
    lifespan=lifespan
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(detection_router)
app.include_router(training_router)


@app.get("/")
async def root():
    return {
        "service": "Road Damage Detection AI Service",
        "version": "1.0.0",
        "status": "running",
        "docs": "/docs"
    }


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host=API_HOST, port=API_PORT)
