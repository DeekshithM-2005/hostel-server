import { Router } from 'express';
import swaggerUi from 'swagger-ui-express';
import openapiDocument from './openapi.json';

const router = Router();

// Serve interactive Swagger UI documentation
router.use('/', swaggerUi.serve);
router.get('/', swaggerUi.setup(openapiDocument));

// Serve raw OpenAPI 3.0 specification JSON
router.get('/openapi.json', (_req, res) => {
  res.setHeader('Content-Type', 'application/json');
  res.json(openapiDocument);
});

export { router as docsRouter };
