# Text-to-Image/Video Generation API

A Spring Boot WebFlux application that provides REST API endpoints for text-to-image generation using Hugging Face models.

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Architecture](#architecture)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Configuration](#configuration)
- [API Endpoints](#api-endpoints)
- [Usage Examples](#usage-examples)
- [Testing](#testing)
- [Important Notes](#important-notes)
- [Troubleshooting](#troubleshooting)
- [Documentation](#documentation)

## 🎯 Overview

This application provides a reactive REST API for generating images from text prompts using Hugging Face's Stable Diffusion models. Built with Spring Boot 4.0.0 and WebFlux for non-blocking, reactive processing.

### Tech Stack

- **Spring Boot 4.0.0** - Application framework
- **Spring WebFlux** - Reactive web framework
- **Java 17** - Programming language
- **Maven** - Dependency management
- **Hugging Face API** - AI model inference
- **Jakarta Validation** - Request validation
- **Spring Boot Actuator** - Health checks and metrics

## ✨ Features

### Core Features

- ✅ **Text-to-Image Generation** - Generate high-quality images from text prompts using Stable Diffusion 2.1
- ✅ **Reactive & Non-blocking** - Built with WebFlux for async operations
- ✅ **API Versioning** - Support for multiple API versions (v1, v2)
- ✅ **Request Validation** - Jakarta Bean Validation for input validation
- ✅ **Retry Mechanism** - Automatic retry with exponential backoff
- ✅ **Timeout Handling** - Configurable timeouts to prevent hanging requests
- ✅ **CORS Support** - Cross-origin resource sharing enabled
- ✅ **Health Checks** - Multiple health check endpoints
- ✅ **Error Handling** - RFC 7807 compliant error responses
- ✅ **Actuator Integration** - Production-ready metrics and monitoring

### Modern Spring Boot Features

- **Validation** - `@Valid`, `@NotBlank`, `@Size` annotations
- **HTTP 202 Accepted** - Proper async response status
- **Global Exception Handler** - Centralized error handling with `ProblemDetail`
- **WebClient** - Non-blocking HTTP client for external API calls
- **Configuration Properties** - Externalized configuration

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     TextController                           │
│  (REST API Endpoints - v1 & v2)                             │
└─────────────────┬───────────────────────────────────────────┘
                  │
                  ├──► TextProcessingService
                  │
                  └──► HuggingFaceService
                       │
                       ├──► Text-to-Image Generation (Stable Diffusion)
                       ├──► Text-to-Video Generation (Not available on free tier)
                       └──► Model Status Checks
                            │
                            └──► Hugging Face Inference API
```

### Key Components

#### Controllers
- **TextController** - Main REST controller with all API endpoints

#### Services
- **TextProcessingService** - Orchestrates text processing and generation
- **HuggingFaceService** - Integrates with Hugging Face API
- **FalAiService** - Alternative provider integration (for paid services)

#### DTOs
- **TextRequest** - Input validation for text
- **TextResponse** - Simple text processing response
- **ImageGenerationResponse** - Image generation result
- **VideoGenerationResponse** - Video generation result

#### Configuration
- **HuggingFaceConfig** - WebClient configuration for API calls
- **GlobalExceptionHandler** - Centralized error handling

## 📦 Prerequisites

- **Java 17** or higher
- **Maven 3.6+**
- **Hugging Face Account** (for API token)
- **Internet connection** (for API calls)

## 🚀 Installation

### 1. Clone the Repository

```bash
git clone <repository-url>
cd video_generator
```

### 2. Set Environment Variables

**Windows PowerShell:**
```powershell
$env:HUGGINGFACE_TOKEN="hf_your_token_here"
```

**Linux/Mac:**
```bash
export HUGGINGFACE_TOKEN="hf_your_token_here"
```

**Get your token from:** https://huggingface.co/settings/tokens

### 3. Build the Application

```bash
./mvnw clean install -DskipTests
```

### 4. Run the Application

```bash
./mvnw spring-boot:run
```

The application will start on `http://localhost:8080`

## ⚙️ Configuration

### application.properties

```properties
spring.application.name=text.video

# Actuator Configuration
management.endpoints.web.exposure.include=health,info,metrics
management.endpoint.health.show-details=when-authorized
management.metrics.enable.jvm=true

# Hugging Face API Configuration
huggingface.api.url=https://api-inference.huggingface.co/models
huggingface.api.token=${HUGGINGFACE_TOKEN:your-token-here}

# Text-to-Image Configuration (WORKING)
huggingface.text-to-image.model=stabilityai/stable-diffusion-2-1
huggingface.image.timeout=60000

# Text-to-Video Configuration (Not available on free tier)
huggingface.text-to-video.model=Wan-AI/Wan2.2-T2V-A14B-Diffusers
huggingface.api.timeout=180000

# Output directories
video.output.directory=./videos
image.output.directory=./images
```

### Configurable Properties

| Property | Description | Default |
|----------|-------------|---------|
| `huggingface.api.token` | Your Hugging Face API token | Required |
| `huggingface.text-to-image.model` | Stable Diffusion model | stabilityai/stable-diffusion-2-1 |
| `huggingface.image.timeout` | Image generation timeout (ms) | 60000 |
| `image.output.directory` | Where to save generated images | ./images |
| `video.output.directory` | Where to save generated videos | ./videos |

## 📡 API Endpoints

### Health & Status Endpoints

#### API Health Check
```http
GET /api/v1/text/health
GET /api/v2/text/health
```
**Response:** `Text API is running!`

#### Video Model Status
```http
GET /api/v1/text/model-status
GET /api/v2/text/model-status
```
**Response:** Status of text-to-video model (currently returns 410 Gone)

#### Image Model Status
```http
GET /api/v1/text/image-model-status
GET /api/v2/text/image-model-status
```
**Response:** `Image Model 'stabilityai/stable-diffusion-2-1' is ready ✓`

#### API Features (v2 only)
```http
GET /api/v2/text/features
```
**Response:** List of API features

### Generation Endpoints

#### Generate Image (✅ WORKING)
```http
POST /api/v1/text/generate-image
POST /api/v2/text/generate-image
Content-Type: application/json

{
  "text": "A beautiful sunset over mountains with vibrant colors"
}
```

**Response (202 Accepted):**
```json
{
  "message": "Image generated successfully",
  "imageUrl": "C:\\images\\image_20251201_143000_A_beautiful_sunset.png",
  "status": "COMPLETED",
  "prompt": "A beautiful sunset over mountains with vibrant colors",
  "processingTimeMs": 42500
}
```

#### Generate Video (❌ Not Available on Free Tier)
```http
POST /api/v1/text/generate-video
POST /api/v2/text/generate-video
Content-Type: application/json

{
  "text": "A cat playing with a ball in a sunny garden"
}
```

**Note:** Returns 410 Gone - video models require paid services.

#### Process Text
```http
POST /api/v1/text/process
POST /api/v2/text/process
Content-Type: application/json

{
  "text": "Your text here"
}
```

**Response:**
```json
{
  "message": "Text received successfully",
  "receivedText": "Your text here",
  "textLength": 14
}
```

### Actuator Endpoints

```http
GET /actuator/health      # Health information
GET /actuator/metrics     # Application metrics
GET /actuator/info        # Application information
```

## 💻 Usage Examples

### PowerShell Examples

#### Check Image Model Status
```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/text/image-model-status"
```

#### Generate an Image
```powershell
$body = @{
    text = "A majestic lion standing on a rock in the African savanna at sunset"
} | ConvertTo-Json

$response = Invoke-RestMethod `
    -Uri "http://localhost:8080/api/v1/text/generate-image" `
    -Method POST `
    -ContentType "application/json" `
    -Body $body `
    -TimeoutSec 90

Write-Host "Image saved to: $($response.imageUrl)"
Start-Process $response.imageUrl
```

#### Batch Image Generation
```powershell
$prompts = @(
    "A futuristic cityscape with flying cars",
    "A serene Japanese garden with cherry blossoms",
    "A steaming cup of coffee on a wooden table"
)

foreach ($prompt in $prompts) {
    $body = @{ text = $prompt } | ConvertTo-Json
    $response = Invoke-RestMethod `
        -Uri "http://localhost:8080/api/v1/text/generate-image" `
        -Method POST `
        -ContentType "application/json" `
        -Body $body
    
    Write-Host "Generated: $($response.imageUrl)"
}
```

### cURL Examples

#### Generate Image
```bash
curl -X POST http://localhost:8080/api/v1/text/generate-image \
  -H "Content-Type: application/json" \
  -d '{"text": "A beautiful landscape with mountains and lakes"}'
```

#### Check Health
```bash
curl http://localhost:8080/api/v1/text/health
```

### JavaScript/Fetch Example

```javascript
async function generateImage(prompt) {
    const response = await fetch('http://localhost:8080/api/v1/text/generate-image', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify({ text: prompt })
    });
    
    const result = await response.json();
    console.log('Image generated:', result.imageUrl);
    return result;
}

generateImage('A sunset over the ocean');
```

## 🧪 Testing

### Automated Test Scripts

We provide PowerShell test scripts for comprehensive testing:

#### Test All Health Endpoints
```powershell
.\test-all-health-endpoints.ps1
```

This script tests:
- API health check
- Video model status (expect 410 Gone)
- Image model status (should be ready)
- Generates a test image if model is ready

#### Test Image Generation
```powershell
.\test-working-image-generation.ps1
```

This script:
- Checks API health
- Generates multiple images with different prompts
- Opens generated images automatically
- Shows processing times and statistics

### Manual Testing with Postman

1. Import the API endpoints
2. Set environment variables
3. Test each endpoint individually

**Example Postman Collection:**
- Health: `GET http://localhost:8080/api/v1/text/health`
- Image Status: `GET http://localhost:8080/api/v1/text/image-model-status`
- Generate Image: `POST http://localhost:8080/api/v1/text/generate-image`

### Validation Testing

#### Valid Request
```json
{
  "text": "A beautiful sunset"
}
```

#### Invalid Request (Empty Text)
```json
{
  "text": ""
}
```
**Response (400 Bad Request):**
```json
{
  "type": "about:blank",
  "title": "Validation Failed",
  "status": 400,
  "detail": "text: Text cannot be blank",
  "instance": "/api/v1/text/generate-image"
}
```

#### Invalid Request (Text Too Long)
```json
{
  "text": "A very long text that exceeds 10000 characters..."
}
```
**Response (400 Bad Request):**
```json
{
  "type": "about:blank",
  "title": "Validation Failed",
  "status": 400,
  "detail": "text: Text must be between 1 and 10000 characters"
}
```

## ⚠️ Important Notes

### Text-to-Video Generation

**Status:** ❌ Not available on free Hugging Face Inference API

All text-to-video models return **410 Gone** error. This includes:
- Wan-AI/Wan2.2-T2V-A14B-Diffusers
- damo-vilab/text-to-video-ms-1.7b
- ali-vilab/text-to-video-ms-1.7b
- cerspense/zeroscope_v2_576w

**Why:** Text-to-video models are computationally expensive and have been removed from the free tier.

**Alternatives for Video Generation:**
1. **Replicate** - https://replicate.com/ (~$0.01-0.10 per video)
2. **fal.ai** - https://fal.ai/ (~$0.05-0.20 per video)
3. **Stability AI** - https://platform.stability.ai/ ($20/month)
4. **Hugging Face Dedicated Endpoints** - $0.60/hour

### Text-to-Image Generation

**Status:** ✅ Working on free tier

- Model: Stable Diffusion 2.1
- Resolution: 512x512 or higher
- Processing time: 30-60 seconds
- No rate limits on free tier (reasonable use)

## 🔧 Troubleshooting

### Issue: "Model is loading"
**Solution:** Wait 30-60 seconds and retry. First request loads the model.

```powershell
# Check status first
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/text/image-model-status"
# If loading, wait and check again
Start-Sleep -Seconds 30
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/text/image-model-status"
```

### Issue: "Invalid or missing API token"
**Solution:** Verify your Hugging Face token is set correctly.

```powershell
# Check if token is set
echo $env:HUGGINGFACE_TOKEN

# Set token
$env:HUGGINGFACE_TOKEN="hf_your_token_here"

# Restart application
```

### Issue: 410 Gone for Video Models
**Solution:** This is expected. Video models require paid services. Use text-to-image instead or integrate with Replicate/fal.ai.

### Issue: Image not found after generation
**Solution:** Check the `imageUrl` in the response and verify the directory exists.

```powershell
# Check if images directory exists
Test-Path "./images"

# Create if missing
New-Item -ItemType Directory -Path "./images" -Force
```

### Issue: Connection timeout
**Solution:** Increase timeout in the request or check your network connection.

```powershell
# Increase timeout to 2 minutes
Invoke-RestMethod -Uri "..." -TimeoutSec 120
```

### Issue: Poor image quality
**Solutions:**
1. Use more detailed prompts
2. Add style descriptors ("photorealistic", "oil painting", "4K", etc.)
3. Try different model in `application.properties`:
   ```properties
   # Higher quality (slower)
   huggingface.text-to-image.model=stabilityai/stable-diffusion-xl-base-1.0
   ```

## 📚 Documentation

### Additional Documentation Files

- **`TEXT_TO_IMAGE_WORKING.md`** - Complete guide for text-to-image generation
- **`IMAGE_MODEL_HEALTH_CHECK.md`** - Health check endpoint documentation
- **`410_GONE_REALITY.md`** - Explanation of video model availability
- **`AUTHENTICATION_GUIDE.md`** - API authentication details
- **`PYTHON_VS_JAVA_COMPARISON.md`** - Comparison with Python implementation

### Prompting Tips

#### Good Prompts
✅ "A photorealistic portrait of a cat wearing sunglasses, studio lighting"
✅ "A fantasy landscape with floating islands and waterfalls, digital art"
✅ "An oil painting of a sunset over the ocean, impressionist style"
✅ "A modern minimalist living room with large windows, 4K photography"

#### Bad Prompts
❌ "Cat" (too vague)
❌ "Something cool" (not descriptive)
❌ "Make it look good" (no clear direction)

#### Prompt Structure
```
[Style] + [Subject] + [Details] + [Lighting/Mood] + [Quality]

Example: "A photorealistic portrait of an elderly man with a white beard, 
warm lighting, detailed wrinkles, 4K, high quality"
```

## 🎯 API Features Summary

| Feature | v1 | v2 | Status |
|---------|----|----|--------|
| Text Processing | ✅ | ✅ | Working |
| Image Generation | ✅ | ✅ | Working |
| Video Generation | ✅ | ✅ | Not Available (410) |
| Health Check | ✅ | ✅ | Working |
| Model Status | ✅ | ✅ | Working |
| Image Model Status | ✅ | ✅ | Working |
| Features List | ❌ | ✅ | Working |
| Validation | ✅ | ✅ | Working |
| Retry Logic | ✅ | ✅ | Working |
| Timeout Handling | ✅ | ✅ | Working |
| CORS | ✅ | ✅ | Working |
| Actuator | ✅ | ✅ | Working |

## 🚀 Future Enhancements

### Potential Features
- [ ] Integrate paid video generation service (Replicate/fal.ai)
- [ ] Database storage for generated content
- [ ] User authentication and authorization
- [ ] Rate limiting
- [ ] Cloud storage integration (S3/Azure Blob)
- [ ] Webhook callbacks for async generation
- [ ] Batch processing
- [ ] Image editing and enhancement
- [ ] Multiple style options
- [ ] Custom model fine-tuning support

## 📝 License

This project is for innovation and testing purposes.

## 🤝 Contributing

Contributions are welcome! Please follow these steps:

1. Fork the repository
2. Create a feature branch
3. Commit your changes
4. Push to the branch
5. Create a Pull Request

## 📞 Support

For issues and questions:
- Check the troubleshooting section
- Review the documentation files
- Check Hugging Face status: https://status.huggingface.co/

## 🙏 Acknowledgments

- **Hugging Face** - For providing the Inference API
- **Stability AI** - For Stable Diffusion models
- **Spring Team** - For Spring Boot and WebFlux
- **OpenAI** - For AI assistance in development

---

**Built with ❤️ using Spring Boot and Hugging Face**

**Last Updated:** December 1, 2025

